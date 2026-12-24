package com.hitel.ssai

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.display.DisplayManager
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.util.Range
import android.util.Size
import android.view.Display
import android.view.Surface
import com.google.ar.core.AugmentedFace
import com.google.ar.core.CameraConfig
import com.google.ar.core.CameraConfigFilter
import com.google.ar.core.Config
import com.google.ar.core.Coordinates2d
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * The owner's camera, drawn once on the GPU for two places: the preview on this phone and the encoder for the customer.
 * The mask is the ARCore face mesh of commit 4acc40c6 (HitelArCoreCapturer) with the same picture; it is drawn into the
 * very camera frame it was measured on. No sound is touched, so the phone call keeps the microphone.
 */
class FaceCamera(private val context:Context,private val listener:Listener) {
    interface Listener{
        /** One encoded picture. Called on the encoder's thread. */
        fun picture(key:Boolean,us:Long,data:ByteArray)
        /** On any thread. [running] is false when no camera could be opened. */
        fun camera(running:Boolean,mask:Boolean,face:Boolean,why:String)
    }
    companion object{const val W=720;const val H=1280;private const val TAG="SsaiFace"}
    private val thread=HandlerThread("face-gl").apply{start()}
    private val gl=Handler(thread.looper)
    private var egl=EGL14.EGL_NO_DISPLAY
    private var ctx=EGL14.EGL_NO_CONTEXT
    private lateinit var config:EGLConfig
    private var idle:EGLSurface=EGL14.EGL_NO_SURFACE
    private class Target(val surface:EGLSurface,var w:Int,var h:Int)
    private var screen:Target?=null;private var screenKey:Surface?=null
    private var coded:Target?=null
    private var encoder:Encoder?=null
    private var cameraTex=0;private var maskTex=0;private var cameraProgram=0;private var maskProgram=0
    private var closed=false
    private var front=true;private var mask=false;private var wanted=false
    private var plain:Plain?=null
    private var ar:Ar?=null
    private var lastSent=0L
    private var seen=false

    init{gl.post{runCatching{setup()}.onFailure{Log.e(TAG,"GL",it);listener.camera(false,false,false,"이 휴대폰에서 영상을 만들지 못했습니다.")}}}

    fun start()=gl.post{wanted=true;restart()}
    fun use(front:Boolean,mask:Boolean)=gl.post{if(this.front!=front||this.mask!=mask){this.front=front;this.mask=mask;if(wanted)restart()}}
    fun preview(s:Surface?,w:Int=0,h:Int=0)=gl.post{
        if(s==null||s!==screenKey){screen?.let{current(idle);EGL14.eglDestroySurface(egl,it.surface)};screen=null;screenKey=null}
        if(s!=null&&!closed){val t=screen;if(t!=null){t.w=w;t.h=h} else if(s.isValid)runCatching{screen=Target(window(s),w,h);screenKey=s}.onFailure{Log.w(TAG,"preview",it)}}
    }
    /** Starts, or restarts, the encoder for what the customer's browser can show. */
    fun encode(codec:String)=gl.post{
        if(closed||encoder?.codec==codec){encoder?.key();return@post}
        stopEncoder()
        runCatching{Encoder(codec).also{encoder=it;coded=Target(window(it.input),W,H)}}
            .onFailure{Log.e(TAG,"encoder $codec",it);stopEncoder();listener.camera(true,ar!=null,seen,"영상을 보낼 준비를 하지 못했습니다.")}
    }
    /** Draws for the customer into someone else's surface instead of an encoder of its own. */
    fun feed(s:Surface)=gl.post{if(!closed)runCatching{coded=Target(window(s),W,H)}.onFailure{Log.e(TAG,"feed",it)}}
    fun key()=gl.post{encoder?.key()}
    fun bitrate(b:Int)=gl.post{encoder?.bitrate(b)}
    fun close()=gl.post{
        if(closed)return@post
        closed=true;wanted=false
        stopCamera();stopEncoder()
        screen?.let{EGL14.eglDestroySurface(egl,it.surface)}
        if(egl!=EGL14.EGL_NO_DISPLAY){
            EGL14.eglMakeCurrent(egl,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT)
            if(idle!=EGL14.EGL_NO_SURFACE)EGL14.eglDestroySurface(egl,idle)
            EGL14.eglDestroyContext(egl,ctx);EGL14.eglReleaseThread()
        }
        thread.quitSafely()
    }

    // ---- GL ----
    private fun setup(){
        egl=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val v=IntArray(2);check(EGL14.eglInitialize(egl,v,0,v,1))
        val out=arrayOfNulls<EGLConfig>(1);val n=IntArray(1)
        check(EGL14.eglChooseConfig(egl,intArrayOf(EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_RENDERABLE_TYPE,EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE,EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT,EGLExt.EGL_RECORDABLE_ANDROID,1,EGL14.EGL_NONE),0,out,0,1,n,0)&&n[0]>0)
        config=out[0]!!
        ctx=EGL14.eglCreateContext(egl,config,EGL14.EGL_NO_CONTEXT,intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION,2,EGL14.EGL_NONE),0)
        check(ctx!=EGL14.EGL_NO_CONTEXT)
        idle=EGL14.eglCreatePbufferSurface(egl,config,intArrayOf(EGL14.EGL_WIDTH,1,EGL14.EGL_HEIGHT,1,EGL14.EGL_NONE),0)
        current(idle)
        cameraTex=texture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES)
        cameraProgram=program("attribute vec2 aPosition;attribute vec2 aUv;uniform mat4 uPos;uniform mat4 uTex;varying vec2 vUv;void main(){gl_Position=uPos*vec4(aPosition,0.,1.);vUv=(uTex*vec4(aUv,0.,1.)).xy;}",
            "#extension GL_OES_EGL_image_external : require\nprecision mediump float;varying vec2 vUv;uniform samplerExternalOES uImage;void main(){gl_FragColor=texture2D(uImage,vUv);}")
        maskProgram=program("attribute vec3 aPosition;attribute vec2 aUv;uniform mat4 uMvp;varying vec2 vUv;void main(){gl_Position=uMvp*vec4(aPosition,1.);vUv=aUv;}",
            "precision mediump float;varying vec2 vUv;uniform sampler2D uImage;void main(){gl_FragColor=texture2D(uImage,vUv);}")
        // Bitmaps are premultiplied, so the picture is blended with ONE.
        maskTex=texture(GLES20.GL_TEXTURE_2D)
        context.assets.open("face/mask.png").use{BitmapFactory.decodeStream(it)}.let{GLUtils.texImage2D(GLES20.GL_TEXTURE_2D,0,it,0);it.recycle()}
    }
    private fun current(s:EGLSurface)=EGL14.eglMakeCurrent(egl,s,s,ctx)
    private fun window(s:Surface)=EGL14.eglCreateWindowSurface(egl,config,s,intArrayOf(EGL14.EGL_NONE),0).also{check(it!=null&&it!=EGL14.EGL_NO_SURFACE){"no window surface"}}
    private fun texture(target:Int):Int {
        val t=IntArray(1);GLES20.glGenTextures(1,t,0);GLES20.glBindTexture(target,t[0])
        for(p in listOf(GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_TEXTURE_MAG_FILTER))GLES20.glTexParameteri(target,p,GLES20.GL_LINEAR)
        for(p in listOf(GLES20.GL_TEXTURE_WRAP_S,GLES20.GL_TEXTURE_WRAP_T))GLES20.glTexParameteri(target,p,GLES20.GL_CLAMP_TO_EDGE)
        return t[0]
    }
    private fun program(v:String,f:String):Int {
        fun shader(type:Int,source:String):Int{val s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,source);GLES20.glCompileShader(s)
            val ok=IntArray(1);GLES20.glGetShaderiv(s,GLES20.GL_COMPILE_STATUS,ok,0);check(ok[0]!=0){GLES20.glGetShaderInfoLog(s)};return s}
        val p=GLES20.glCreateProgram();GLES20.glAttachShader(p,shader(GLES20.GL_VERTEX_SHADER,v));GLES20.glAttachShader(p,shader(GLES20.GL_FRAGMENT_SHADER,f));GLES20.glLinkProgram(p)
        val ok=IntArray(1);GLES20.glGetProgramiv(p,GLES20.GL_LINK_STATUS,ok,0);check(ok[0]!=0){GLES20.glGetProgramInfoLog(p)};return p
    }
    private fun floats(vararg v:Float):FloatBuffer=ByteBuffer.allocateDirect(v.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(v).apply{position(0)}
    private val quad=floats(-1f,-1f,1f,-1f,-1f,1f,1f,1f)
    private val square=floats(0f,0f,1f,0f,0f,1f,1f,1f)
    private val same=FloatArray(16).also{Matrix.setIdentityM(it,0)}
    private fun image(uv:FloatBuffer,pos:FloatArray,tex:FloatArray){
        GLES20.glUseProgram(cameraProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,cameraTex)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(cameraProgram,"uImage"),0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(cameraProgram,"uPos"),1,false,pos,0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(cameraProgram,"uTex"),1,false,tex,0)
        attribute(cameraProgram,"aPosition",2,quad);attribute(cameraProgram,"aUv",2,uv)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4)
    }
    private fun attribute(p:Int,name:String,size:Int,b:FloatBuffer){b.position(0);val at=GLES20.glGetAttribLocation(p,name);GLES20.glEnableVertexAttribArray(at);GLES20.glVertexAttribPointer(at,size,GLES20.GL_FLOAT,false,0,b)}
    /** [draw] gets true for the owner's own view, which stays like a mirror; the customer sees the picture the right way round. */
    private fun show(ns:Long,draw:(mirror:Boolean,w:Int,h:Int)->Unit){
        screen?.let{t->if(current(t.surface)){clear(t.w,t.h);draw(true,t.w,t.h);if(!EGL14.eglSwapBuffers(egl,t.surface)){current(idle);EGL14.eglDestroySurface(egl,t.surface);screen=null;screenKey=null}}}
        coded?.let{t->
            // At most 30 pictures a second, also from cameras that give more.
            if(ns-lastSent<30_000_000L&&ns>lastSent)return@let
            lastSent=ns
            if(current(t.surface)){clear(t.w,t.h);draw(false,t.w,t.h);EGLExt.eglPresentationTimeANDROID(egl,t.surface,ns);EGL14.eglSwapBuffers(egl,t.surface)}
        }
        current(idle)
    }
    private fun clear(w:Int,h:Int){GLES20.glViewport(0,0,w,h);GLES20.glDisable(GLES20.GL_BLEND);GLES20.glDisable(GLES20.GL_DEPTH_TEST);GLES20.glClearColor(0f,0f,0f,1f);GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)}
    private fun rotation()=context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)?.rotation?:0

    // ---- Which camera path runs ----
    private fun stopCamera(){plain?.stop();plain=null;ar?.stop();ar=null}
    private fun restart(){
        if(closed)return
        stopCamera();seen=false
        if(mask){
            val made=runCatching{Ar().also{ar=it;it.begin()}}
            if(made.isSuccess){listener.camera(true,true,false,"");return}
            Log.w(TAG,"mask",made.exceptionOrNull());ar?.stop();ar=null;mask=false
            openPlain("이 휴대폰에서는 가면을 쓸 수 없어 원본 얼굴로 보냅니다.")
        }else openPlain("")
    }
    private fun openPlain(note:String,again:Boolean=true){
        runCatching{Plain(note).also{plain=it;it.begin()}}.onFailure{
            Log.w(TAG,"camera",it);plain?.stop();plain=null
            // ARCore gives the camera back a moment after it stops.
            if(again)gl.postDelayed({if(!closed&&wanted&&plain==null&&ar==null)openPlain(note,false)},600)
            else listener.camera(false,false,false,"카메라를 열지 못했습니다. 다른 앱이 쓰고 있는지 확인해 주세요.")
        }
    }

    private inner class Plain(val note:String) {
        private val tex=SurfaceTexture(cameraTex);private val out=Surface(tex)
        private var device:CameraDevice?=null;private var stopped=false
        private var aspect=W.toFloat()/H
        private val m=FloatArray(16);private val pos=FloatArray(16);private val t=FloatArray(16)
        @SuppressLint("MissingPermission") fun begin(){
            val manager=context.getSystemService(CameraManager::class.java)
            fun facing(id:String)=manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING)
            val want=if(front)CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
            val id=manager.cameraIdList.let{ids->ids.firstOrNull{facing(it)==want}?:ids.first()}
            val c=manager.getCameraCharacteristics(id)
            mirrored=facing(id)==CameraCharacteristics.LENS_FACING_FRONT
            val sizes=c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)!!.getOutputSizes(SurfaceTexture::class.java)
            val size=sizes.firstOrNull{it.width==1280&&it.height==720}?:sizes.filter{it.width<=1920}.maxByOrNull{it.width*it.height}?:Size(640,480)
            val side=(c.get(CameraCharacteristics.SENSOR_ORIENTATION)?:90)%180!=0
            aspect=if(side)size.height.toFloat()/size.width else size.width.toFloat()/size.height
            tex.setDefaultBufferSize(size.width,size.height)
            tex.setOnFrameAvailableListener({frame()},gl)
            val rates=c.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES).orEmpty()
            val rate=rates.filter{it.upper==30}.minByOrNull{it.lower}?:rates.maxByOrNull{it.upper}
            manager.openCamera(id,object:CameraDevice.StateCallback(){
                override fun onOpened(d:CameraDevice){
                    if(stopped){d.close();return}
                    device=d
                    runCatching{session(d,rate)}.onFailure{lost("open",it)}
                }
                override fun onDisconnected(d:CameraDevice){d.close();lost("disconnected",null)}
                override fun onError(d:CameraDevice,code:Int){d.close();lost("error $code",null)}
            },gl)
        }
        private var mirrored=true
        @Suppress("DEPRECATION") private fun session(d:CameraDevice,rate:Range<Int>?){
            val r=d.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply{addTarget(out);if(rate!=null)set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,rate)}
            d.createCaptureSession(listOf(out),object:CameraCaptureSession.StateCallback(){
                override fun onConfigured(s:CameraCaptureSession){
                    if(stopped)return
                    runCatching{s.setRepeatingRequest(r.build(),null,gl);listener.camera(true,false,false,note)}.onFailure{lost("request",it)}
                }
                override fun onConfigureFailed(s:CameraCaptureSession)=lost("configure",null)
            },gl)
        }
        private fun lost(what:String,e:Throwable?){
            if(stopped)return
            Log.w(TAG,"camera $what",e);stop();if(plain===this)plain=null
            gl.postDelayed({if(!closed&&wanted&&plain==null&&ar==null)openPlain(note,false)},800)
        }
        private fun frame(){
            if(stopped||closed)return
            current(idle)
            runCatching{tex.updateTexImage()}.onFailure{return}
            tex.getTransformMatrix(m)
            val turn=rotation()
            show(tex.timestamp){mirror,w,h->
                // Right way round first, then as the phone is held, then mirrored again for the owner's view.
                val a=if(turn%2==0)aspect else 1/aspect;val o=w.toFloat()/h
                Matrix.setIdentityM(pos,0)
                if(mirror&&mirrored)Matrix.scaleM(pos,0,-1f,1f,1f)
                Matrix.scaleM(pos,0,if(a>o)a/o else 1f,if(a>o)1f else o/a,1f)
                Matrix.rotateM(pos,0,turn*90f,0f,0f,1f)
                if(mirrored)Matrix.scaleM(pos,0,-1f,1f,1f)
                System.arraycopy(m,0,t,0,16)
                image(square,pos,t)
            }
        }
        fun stop(){if(stopped)return;stopped=true;runCatching{device?.close()};tex.setOnFrameAvailableListener(null);out.release();tex.release()}
    }

    private inner class Ar {
        private var session:Session?=null;private var turn=-1;private var last=0L;private var stopped=false
        private val uv=floats(0f,0f,1f,0f,0f,1f,1f,1f)
        private val model=FloatArray(16);private val view=FloatArray(16);private val proj=FloatArray(16);private val mv=FloatArray(16);private val mvp=FloatArray(16);private val pos=FloatArray(16);private val out=FloatArray(16)
        fun begin(){
            val s=Session(context);session=s
            val list=s.getSupportedCameraConfigs(CameraConfigFilter(s).setFacingDirection(CameraConfig.FacingDirection.FRONT))
            check(list.isNotEmpty()){"no front camera for ARCore"}
            // The largest picture for the GPU among those the phone offers.
            s.cameraConfig=list.maxByOrNull{it.textureSize.width}!!
            s.configure(Config(s).apply{augmentedFaceMode=Config.AugmentedFaceMode.MESH3D;updateMode=Config.UpdateMode.LATEST_CAMERA_IMAGE
                planeFindingMode=Config.PlaneFindingMode.DISABLED;lightEstimationMode=Config.LightEstimationMode.DISABLED})
            s.setCameraTextureName(cameraTex)
            geometry();s.resume();gl.post(loop)
        }
        private fun geometry(){val r=rotation();if(r!=turn){session!!.setDisplayGeometry(r,W,H);turn=r}}
        private val loop=object:Runnable{override fun run(){
            if(stopped||closed)return
            val began=System.nanoTime()
            try{
                current(idle);geometry()
                val f=session!!.update()
                if(f.timestamp>0&&f.timestamp!=last){
                    last=f.timestamp
                    quad.position(0);uv.position(0)
                    f.transformCoordinates2d(Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES,quad,Coordinates2d.TEXTURE_NORMALIZED,uv)
                    f.camera.getViewMatrix(view,0);f.camera.getProjectionMatrix(proj,0,.01f,100f)
                    val faces=session!!.getAllTrackables(AugmentedFace::class.java).filter{it.trackingState==TrackingState.TRACKING}
                    if(faces.isNotEmpty()!=seen){seen=faces.isNotEmpty();listener.camera(true,true,seen,"")}
                    show(f.timestamp){mirror,_,_->
                        // ARCore gives the front camera as a mirror.
                        Matrix.setIdentityM(pos,0);if(!mirror)Matrix.scaleM(pos,0,-1f,1f,1f)
                        image(uv,pos,same)
                        GLES20.glEnable(GLES20.GL_BLEND);GLES20.glBlendFunc(GLES20.GL_ONE,GLES20.GL_ONE_MINUS_SRC_ALPHA)
                        GLES20.glUseProgram(maskProgram)
                        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,maskTex);GLES20.glUniform1i(GLES20.glGetUniformLocation(maskProgram,"uImage"),0)
                        faces.forEach{face->
                            face.centerPose.toMatrix(model,0)
                            Matrix.multiplyMM(mv,0,view,0,model,0);Matrix.multiplyMM(mvp,0,proj,0,mv,0);Matrix.multiplyMM(out,0,pos,0,mvp,0)
                            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(maskProgram,"uMvp"),1,false,out,0)
                            attribute(maskProgram,"aPosition",3,face.meshVertices);attribute(maskProgram,"aUv",2,face.meshTextureCoordinates)
                            val t=face.meshTriangleIndices;t.position(0)
                            GLES20.glDrawElements(GLES20.GL_TRIANGLES,t.remaining(),GLES20.GL_UNSIGNED_SHORT,t)
                        }
                        GLES20.glDisable(GLES20.GL_BLEND)
                    }
                }
            }catch(e:Exception){
                Log.w(TAG,"mask stopped",e)
                stop();if(ar===this@Ar)ar=null;mask=false
                if(wanted)openPlain("가면이 멈춰 원본 얼굴로 바꿨습니다.")
                return
            }
            gl.postDelayed(this,maxOf(1,33-(System.nanoTime()-began)/1_000_000))
        }}
        fun stop(){if(stopped)return;stopped=true;gl.removeCallbacks(loop);session?.let{runCatching{it.pause()};it.close()};session=null}
    }

    // ---- Encoder ----
    private fun stopEncoder(){coded?.let{current(idle);EGL14.eglDestroySurface(egl,it.surface)};coded=null;encoder?.stop();encoder=null}
    private inner class Encoder(val codec:String) {
        private val mime=if(codec=="vp8")MediaFormat.MIMETYPE_VIDEO_VP8 else MediaFormat.MIMETYPE_VIDEO_AVC
        private var head=ByteArray(0);@Volatile private var stopped=false
        private val work=HandlerThread("face-encoder").apply{start()}
        val input:Surface
        private val media:MediaCodec
        init{
            fun format(profile:Boolean)=MediaFormat.createVideoFormat(mime,W,H).apply{
                setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE,900_000);setInteger(MediaFormat.KEY_FRAME_RATE,30);setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,4)
                if(profile){
                    setInteger(MediaFormat.KEY_BITRATE_MODE,MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR)
                    if(codec!="vp8"){setInteger(MediaFormat.KEY_PROFILE,MediaCodecInfo.CodecProfileLevel.AVCProfileBaseline);setInteger(MediaFormat.KEY_LEVEL,MediaCodecInfo.CodecProfileLevel.AVCLevel31)}
                }
            }
            fun open(profile:Boolean)=MediaCodec.createEncoderByType(mime).also{m->
                m.setCallback(object:MediaCodec.Callback(){
                    override fun onInputBufferAvailable(c:MediaCodec,i:Int)=Unit
                    override fun onOutputBufferAvailable(c:MediaCodec,i:Int,b:MediaCodec.BufferInfo){
                        if(stopped)return
                        runCatching{
                            val data=c.getOutputBuffer(i)?.let{o->o.position(b.offset);o.limit(b.offset+b.size);ByteArray(b.size).also(o::get)}
                            c.releaseOutputBuffer(i,false)
                            if(data==null||data.isEmpty())return
                            // The decoder's settings travel in front of every full picture, so a late customer can start there.
                            if(b.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG!=0){if(codec!="vp8")head=data;return}
                            val key=b.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME!=0
                            listener.picture(key,b.presentationTimeUs,if(key&&head.isNotEmpty())head+data else data)
                        }
                    }
                    override fun onError(c:MediaCodec,e:MediaCodec.CodecException){Log.w(TAG,"encoder",e);gl.post{if(encoder===this@Encoder){stopEncoder();if(!closed)encode(codec)}}}
                    override fun onOutputFormatChanged(c:MediaCodec,f:MediaFormat)=Unit
                },Handler(work.looper))
                try{m.configure(format(profile),null,null,MediaCodec.CONFIGURE_FLAG_ENCODE)}catch(e:Exception){m.release();throw e}
            }
            media=runCatching{open(true)}.getOrElse{Log.w(TAG,"plain encoder settings",it);open(false)}
            input=media.createInputSurface();media.start()
        }
        fun key(){runCatching{media.setParameters(Bundle().apply{putInt(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME,0)})}}
        fun bitrate(b:Int){runCatching{media.setParameters(Bundle().apply{putInt(MediaCodec.PARAMETER_KEY_VIDEO_BITRATE,b)})}}
        fun stop(){stopped=true;runCatching{media.stop()};media.release();input.release();work.quitSafely()}
    }
}
