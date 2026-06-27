package com.callstudent.model;

public class Student {
    private String id;
    private String name;
    private int callCount;
    private int answerCount;

    public Student() {}
    public Student(String id, String name) {
        this.id = id;
        this.name = name;
        this.callCount = 0;
        this.answerCount = 0;
    }
    public String getId() {
        return id;
    }
    public void setId(String id) {
        this.id = id;
    }
    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }
    public int getCallCount() {
        return callCount;
    }
    public void setCallCount(int callCount) {
        this.callCount = callCount;
    }
    public void addCallCount() {
        this.callCount++;
    }
    public int getAnswerCount() {
        return answerCount;
    }
    public void setAnswerCount(int answerCount) {
        this.answerCount = answerCount;
    }
    public void addAnswerCount() {
        this.answerCount++;
    }
    public double getAnswerRate() {
        if (callCount == 0) {
            return 0.0;
        }
        return (double) answerCount / callCount * 100;
    }
    public void reset() {
        this.callCount = 0;
        this.answerCount = 0;
    }
    @Override
    public String toString() {
        return name + "(" + id + ")";
    }
}
