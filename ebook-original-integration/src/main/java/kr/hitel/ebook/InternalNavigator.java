package kr.hitel.ebook;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
/** Call only a component actually linked in this application. */
public final class InternalNavigator {
    private final RouteTable routes;
    public InternalNavigator(RouteTable routes){this.routes=routes;}
    public void open(Activity host,String module,String original,Bundle args) throws PackageManager.NameNotFoundException {
        String linked=routes.resolve(module,original);
        ComponentName name=new ComponentName(host.getPackageName(),linked);
        host.getPackageManager().getActivityInfo(name,0);
        Intent intent=new Intent().setComponent(name);
        if(args!=null) intent.putExtras(args);
        host.startActivity(intent);
    }
}
