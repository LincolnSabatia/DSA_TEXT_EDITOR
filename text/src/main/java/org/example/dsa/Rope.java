package org.example.dsa;


public class Rope {
    private  RopeNode root;

    public void append(String s)
    {
        RopeNode newLeaf = new RopeNode(s);
        if(root == null)
        {
            root = newLeaf;
        }
        else
        {
           // root =  new RopeNode(root, newLeaf);
            RopeNode temp = new RopeNode(null);
            temp.left = root;
            temp.right = newLeaf;
            temp.weight = root.length();
            root = temp;
           // root = new RopeNode(root, newLeaf);
        }
    }
    public String toString() {
        StringBuilder sb = new StringBuilder();
        inorder(root, sb);
        return sb.toString();
    }

    public void inorder(RopeNode node, StringBuilder sb)
    {
        if(node == null) return;
        inorder(node.left, sb);
        if(node.str != null)
        {
            sb.append(node.str);
        }
        inorder(node.right, sb);
   }
    public int length()
    {
        return root==null? 0: root.length();
    }

}
