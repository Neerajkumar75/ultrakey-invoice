
package com.ultrakey.invoice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.ultrakey.invoice.entity.Client;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {

}
