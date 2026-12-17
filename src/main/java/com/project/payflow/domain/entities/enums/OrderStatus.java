package com.project.payflow.domain.entities.enums;

public enum OrderStatus {
    PENDING(1), 
    PROCESSING(2), 
    PAID(3), 
    FAILED(4); 

    private int code; 

    private OrderStatus (int code){
        this.code = code; 
    }

    public int getCode(){
        return this.code; 
    }

    public static OrderStatus valueOf(int code){
        for(OrderStatus x: OrderStatus.values()){
            if(x.getCode() == code) return x; 
        }
        throw new IllegalArgumentException("Invalid Code of OrderStatus"); 
    }


}
