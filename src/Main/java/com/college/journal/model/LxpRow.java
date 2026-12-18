// LxpRow.java
package com.college.journal.model;

public class LxpRow {
    private String surname;
    private String name;
    private String patronymic;
    private String group;
    private String fgosGroup;
    private String lxpSubject;
    private String fgosSubject;
    private double score;
    public String getSurname() { return surname; }
    public void setSurname(String surname) { this.surname = surname; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPatronymic() { return patronymic; }
    public void setPatronymic(String patronymic) { this.patronymic = patronymic; }
    public String getGroup() { return group; }
    public void setGroup(String group) { this.group = group; }
    public String getFgosGroup() { return fgosGroup; }
    public void setFgosGroup(String fgosGroup) { this.fgosGroup = fgosGroup; }
    public String getLxpSubject() { return lxpSubject; }
    public void setLxpSubject(String lxpSubject) { this.lxpSubject = lxpSubject; }
    public String getFgosSubject() { return fgosSubject; }
    public void setFgosSubject(String fgosSubject) { this.fgosSubject = fgosSubject; }
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
}