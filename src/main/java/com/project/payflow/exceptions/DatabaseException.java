package com.project.payflow.exceptions;

public class DatabaseException extends RuntimeException{
    public DatabaseException(String msg){
        super(msg); 
    }
}
