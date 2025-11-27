package org.example.dsa;

public class DoubleLinkedList {
    private ListNode head;
    private ListNode tail;
    private long length;


    public void prepend(Rope root)
    {
        ListNode node  = new ListNode(root);
        if(head == null)
        {
         head =    node;
         tail = node;
        }
        else{
            node.next = head;
            head.prev  = node;
            head = node;
        }
        length++;
    }

    public void append(Rope root)
    {
        ListNode node = new ListNode(root);
        if(tail == null)
        {
            head = node;
            tail = node;
        }
        else
        {
            node.prev = tail;
            tail.next = node;
            tail = node;
        }
        length++;
    }

    public Rope get(long index)
    {
        if(index >=  length) return  null;
        if(length/2 >index)
        {
            int start=0;
            ListNode temp = head;
            while(start ++ < index)
            {
                temp = temp.next;
            }
            return temp.value;

        }
        else
        {
            long tempLen = length-1;
            ListNode temp = tail;
            while(index < tempLen--)
            {
                temp = temp.prev;
            }
            return temp.value;

        }
    }
    public long size()
    {
        return  this.length;
    }



}
