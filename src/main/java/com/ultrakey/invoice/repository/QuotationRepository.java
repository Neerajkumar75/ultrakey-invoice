
package com.ultrakey.invoice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.ultrakey.invoice.entity.Quotation;

@Repository
public interface QuotationRepository extends JpaRepository<Quotation, Long> {

}
