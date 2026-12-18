// Subject.java
package com.college.journal.model;
import java.util.ArrayList;
import java.util.List;

public class Subject {
    private String fgosName;
    private String lxpName;
    private int totalHoursFgos;
    private List<Topic> topics = new ArrayList<>();
    public String getFgosName() { return fgosName; }
    public void setFgosName(String fgosName) { this.fgosName = fgosName; }
    public String getLxpName() { return lxpName; }
    public void setLxpName(String lxpName) { this.lxpName = lxpName; }
    public int getTotalHoursFgos() { return totalHoursFgos; }
    public void setTotalHoursFgos(int totalHoursFgos) { this.totalHoursFgos = totalHoursFgos; }
    public List<Topic> getTopics() { return topics; }
    public void setTopics(List<Topic> topics) { this.topics = topics; }
}