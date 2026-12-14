
package com.ultrakey.invoice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.ultrakey.invoice.entity.Payment;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

}
