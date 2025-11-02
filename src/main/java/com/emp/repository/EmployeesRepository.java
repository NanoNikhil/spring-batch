package com.emp.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.emp.entity.Employees;

public interface EmployeesRepository extends JpaRepository<Employees, Long>{

}
