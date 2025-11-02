package com.emp.appconfig;

import org.springframework.batch.item.ItemProcessor;

import com.emp.entity.Employees;

public class EmployeeDataProcessor implements ItemProcessor<Employees, Employees>{

	@Override
	public Employees process(Employees employee) throws Exception {
	        return employee;
	}

}