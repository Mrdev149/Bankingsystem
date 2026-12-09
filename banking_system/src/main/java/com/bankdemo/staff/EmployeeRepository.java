package com.bankdemo.staff;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    String DTO = "select new com.bankdemo.staff.EmployeeDto(e.id, u.fullName, u.username, e.branch, "
            + "e.jobTitle, e.salary, e.hiredOn) from Employee e join User u on u.id = e.userId ";

    @Query(DTO + "order by e.id")
    List<EmployeeDto> listAll();

    @Query(DTO + "where e.userId = :userId")
    Optional<EmployeeDto> findDtoByUserId(@Param("userId") Long userId);

    @Query(DTO + "where e.id = :id")
    Optional<EmployeeDto> findDtoById(@Param("id") Long id);
}