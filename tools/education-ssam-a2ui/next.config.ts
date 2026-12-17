import type {NextConfig} from "next";
const config:NextConfig={output:"export",basePath:"/hitel-room/education/ssam",trailingSlash:true,images:{unoptimized:true},devIndicators:false,poweredByHeader:false,webpack:(config,{isServer})=>{if(!isServer){config.resolve.fallback={...config.resolve.fallback,fs:false};}return config;}};
export default config;
