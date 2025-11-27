package org.example.dsa;

public class RopeNode {

    String str;
    RopeNode left;
    RopeNode right;
    int weight ;

    public RopeNode(String str)
    {
        this.str = str;
        this.weight = (str != null)? str.length():0;
    }

    public  RopeNode(RopeNode left, RopeNode right)
    {
        this.left = left;
        this.right = right;
        this.str = null;
        this.weight = (left != null) ? left.length():0;
    }
    public int length() {
        if (str != null) return str.length();
        int leftLen = (left != null)? left.length():0;
        int rightLen = (right != null)? right.length():0;
        return leftLen + rightLen;
    }
}
