// ScheduleEntry.java
package com.college.journal.model;
import java.time.LocalDate;

public class ScheduleEntry {
    private LocalDate date;
    private String time;
    private String subject;
    private String room;
    private String teacher;
    private String group;
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }
    public String getTeacher() { return teacher; }
    public void setTeacher(String teacher) { this.teacher = teacher; }
    public String getGroup() { return group; }
    public void setGroup(String group) { this.group = group; }
}