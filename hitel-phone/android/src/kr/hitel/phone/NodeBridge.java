package kr.hitel.phone;

final class NodeBridge {
    static {
        System.loadLibrary("c++_shared");
        System.loadLibrary("node");
        System.loadLibrary("nodebridge");
    }
    static native int start(String[] args);
}
