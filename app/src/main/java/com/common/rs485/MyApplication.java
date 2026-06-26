package com.common.rs485;

import android.app.Application;
import android.util.Log;

import com.common.apiutil.util.SDKUtil;
import com.common.apiutil.util.SystemUtil;

public class MyApplication extends Application {
    private static int[] config = null;
    private String internal_Model;

    @Override
    public void onCreate() {
        super.onCreate();

        SDKUtil.getInstance(this).initSDK();

        if (!SystemUtil.isInstallServiceApk()) {
            Log.d("tagg", "API 调用 >> 系统反射");
        }else {
            Log.d("tagg", "API 调用 >> 服务APK");
        }

//        SystemUtil.getProperty("ro.serial.port.hardreader", "")
        internal_Model = SystemUtil.getInternalModel();
        setConfig(ConfigureUtil.COMMON);
//        initConfig();
//        moneyBox = MoneyBox.getInstance(this);
//        powerUtil = PowerUtil.getInstance(this);
//        fingerPrint = FingerPrint.getInstance(this);
//        magneticCard = MagneticCard.getInstance(this);
//        readerMonitor = ReaderMonitor.getInstance(this);
//        pn512 = PN512.getInstance(this);

//        refWatcher = LeakCanary.install(this);
//        SystemClock.sleep(3000);
    }
//    //提供给外部调用的方法
//    public static RefWatcher getRefWatcher() {
//
//        return refWatcher;
//    }

    public static void setConfig(int[] config) {
        MyApplication.config = config;
    }

    public static int[] getConfig() {
        return config;
    }

    private void initConfig() {
        /*if(internal_Model.equals("S1")){
            setConfig(ConfigureUtil.S1);
        }else */

        String[] testSupports = SystemUtil.getDeviceSupport();
        if(testSupports != null){
            setConfig(StringArrayToIntArray(testSupports));
        }else{
            if (internal_Model.equals("T20")) {
                setConfig(ConfigureUtil.T20);
            } else if (internal_Model.equals("T20P")) {
                setConfig(ConfigureUtil.T20P);
            } else if (internal_Model.equals("C1B")) {
                setConfig(ConfigureUtil.C1B);
            } /*else if (internal_Model.equals("C11")) {
                setConfig(ConfigureUtil.C11);
            }*/ else if ("T20B".equals(internal_Model)) {
                setConfig(ConfigureUtil.T20B);
            } else if ("C1P".equals(internal_Model)) {
                setConfig(ConfigureUtil.C1P);
            }  else if ("TPS967M".equals(internal_Model)) {
                setConfig(ConfigureUtil.TPS967M);
            }  else if ("F10B".equals(internal_Model)) {
                setConfig(ConfigureUtil.F10B);
            }  else if ("TPS980B".equals(internal_Model)) {
                setConfig(ConfigureUtil.TPS980B);
            } else if ("C1Pro".equals(internal_Model)) {
                setConfig(ConfigureUtil.C1Pro);
            } else if ("TPS900".equals(internal_Model)) {
                setConfig(ConfigureUtil.TPS900);
            } else if ("S8G".equals(internal_Model)) {
                setConfig(ConfigureUtil.S8G);
            } else if ("M8".equals(internal_Model)) {
                setConfig(ConfigureUtil.M8);
            } else if ("V502".equals(internal_Model)) {
                setConfig(ConfigureUtil.V502);
            } else if ("T10".equals(internal_Model)) {
                setConfig(ConfigureUtil.T10);
            } else {
                setConfig(ConfigureUtil.COMMON);
            }
        }

    }

    public int[] StringArrayToIntArray(String[] arr){
        int[] array = new int[arr.length];
        for (int i = 0; i < arr.length; i++) {
            array[i] = Integer.parseInt(arr[i]);
        }
        return array;
    }
}
