package com.project.payflow.domain.entities;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.project.payflow.domain.entities.enums.OrderStatus;
import com.project.payflow.exceptions.BusinessException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity 
@Table(name = "orders")
public class Order {
    
    @Id 
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id; 
    
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user; 
    
    @Column(name = "description", length = 255, nullable = false)
    private String description;     
    @Column(name = "amount", nullable = false)
    private BigDecimal amount; 
    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private OrderStatus status; 
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant created_at; 
    @Column(name = "updated_at", nullable = false)
    private Instant updated_at;

    @OneToOne(mappedBy = "order", fetch = FetchType.LAZY)    
    private Receipts receipts; 

    @Version
    private Long version; //sem set e sem estar no construtor. valor controlado pelo hibernate

    public Order(){}

    public Order(UUID id, User user, String description, BigDecimal amount, OrderStatus status, Instant created_at,
            Instant updated_at, Receipts receipts) {
        this.id = id;
        this.user = user;
        this.description = description;
        this.amount = amount;
        this.status = status;
        this.created_at = created_at;
        this.updated_at = updated_at;
        this.receipts = receipts; 
    }
        
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Receipts getReceipts() {
        return receipts;
    }

    public void setReceipts(Receipts receipts) {
        this.receipts = receipts;
    } 

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public Instant getCreated_at() {
        return created_at;
    }

    public void setCreated_at(Instant created_at) {
        this.created_at = created_at;
    }

    public Instant getUpdated_at() {
        return updated_at;
    }

    public void setUpdated_at(Instant updated_at) {
        this.updated_at = updated_at;
    }

    public void markAsPaid(){
        if(this.status == OrderStatus.PAID || this.status != OrderStatus.PROCESSING){
            throw new BusinessException("Estado invalido"); 
        }        
        this.status = OrderStatus.PAID; 
        this.updated_at = Instant.now(); 
    }

    public void markAsProcessing(){
        if(this.status != OrderStatus.PENDING && this.status != OrderStatus.FAILED){
            throw new BusinessException("Pedido no status " + this.status + " nao pode ser colocado em processamento!"); 
        }
        this.status = OrderStatus.PROCESSING; 
        this.updated_at = Instant.now(); 
    }

    public void markAsFailed(){
        if(this.status == OrderStatus.PAID || this.status != OrderStatus.PROCESSING){
            throw new BusinessException("Estado invalido"); 
        }
        this.status = OrderStatus.FAILED; 
        this.updated_at = Instant.now(); 
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((id == null) ? 0 : id.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        Order other = (Order) obj;
        if (id == null) {
            if (other.id != null)
                return false;
        } else if (!id.equals(other.id))
            return false;
        return true;
    }

    

    
    
}
