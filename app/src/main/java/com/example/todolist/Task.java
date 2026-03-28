package com.example.todolist;

public class Task {

    String title;
    int requestCode;

    public Task(String title, int requestCode) {
        this.title = title;
        this.requestCode = requestCode;
    }

    @Override
    public String toString() {
        return title;
    }
}