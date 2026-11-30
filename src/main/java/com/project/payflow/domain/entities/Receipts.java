package com.project.payflow.domain.entities;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity 
@Table(name = "receipts")
public class Receipts {
    @Id 
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;     
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order; 
    @Column(name = "s3_key", nullable = false, length = 250)
    private String s3_key; 
    @Column (name = "file_url", nullable = false, length = 500)
    private String file_url; 
    @Column (name = "generated_at", nullable = false, updatable = false)
    private Instant generated_at;

    public Receipts() {
    }    

    public Receipts(UUID id, Order order, String s3_key, String file_url, Instant generated_at) {
        this.id = id;
        this.order = order;
        this.s3_key = s3_key;
        this.file_url = file_url;
        this.generated_at = generated_at;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public String getS3_key() {
        return s3_key;
    }

    public void setS3_key(String s3_key) {
        this.s3_key = s3_key;
    }

    public String getFile_url() {
        return file_url;
    }

    public void setFile_url(String file_url) {
        this.file_url = file_url;
    }

    public Instant getGenerated_at() {
        return generated_at;
    }

    public void setGenerated_at(Instant generated_at) {
        this.generated_at = generated_at;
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
        Receipts other = (Receipts) obj;
        if (id == null) {
            if (other.id != null)
                return false;
        } else if (!id.equals(other.id))
            return false;
        return true;
    }     

    
    
}
