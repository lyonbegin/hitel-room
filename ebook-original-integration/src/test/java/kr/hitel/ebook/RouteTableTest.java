package kr.hitel.ebook;
public final class RouteTableTest {
    public static void main(String[] args) {
        RouteTable r=new RouteTable();
        r.register("test-a","OriginalActivity","test.a.LinkedActivity");
        r.register("test-b","OriginalActivity","test.b.LinkedActivity");
        if(!r.resolve("test-a","OriginalActivity").equals("test.a.LinkedActivity")) throw new AssertionError("a");
        if(!r.resolve("test-b","OriginalActivity").equals("test.b.LinkedActivity")) throw new AssertionError("b");
        try {r.resolve("absent","OriginalActivity");throw new AssertionError("missing route accepted");}catch(IllegalStateException expected){}
        try {r.register("test-a","OriginalActivity","test.a.Other");throw new AssertionError("duplicate accepted");}catch(IllegalStateException expected){}
        System.out.println("PASS: internal route isolation, missing route, duplicate route");
    }
}
