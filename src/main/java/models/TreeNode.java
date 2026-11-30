package models;

import java.util.ArrayList;
import java.util.List;

/**
 * TreeNode
 * Class to define and function or-tree behaviour
 * Nodes have a schedule and validity for data, and maintain 
 *  parental and children relationship (1 parent --> n children)
 */
public class TreeNode {
    private final Schedule schedule;
    private final List<TreeNode> children;
    private final String pastKey;
    private TreeNode parent;
    public enum validity {
        YES, NO, MAYBE
    }
    private validity valid = validity.MAYBE;

        
    public TreeNode(Schedule s, String pkey, TreeNode parent) {
        this.schedule = s;
        children = new ArrayList<>();
        pastKey = pkey;
        this.parent = parent;
    }
    
    public TreeNode(Schedule s, String pkey) {
        this.schedule = s;
        children = new ArrayList<>();
        pastKey = pkey;
        parent = null;
    }


    public void addChild(TreeNode child) {
        children.add(child);
        child.parent = this;
    }

    public void removeChild(TreeNode child) {
        children.remove(child);
    }

    public List<TreeNode> getChildren() {
        return children;
    }

    public String getPastKey() {
        return pastKey;
    }

    public TreeNode getParent() {
        return parent;
    }

    // public void setPastKey(String key) {
    //     pastKey = new String(key);
    // }

    public void setValidity(validity v) {
        this.valid = v;
    }

    public validity getValidity(){
        return this.valid;
    }

    public Schedule getSchedule(){
        return this.schedule;
    }

}
