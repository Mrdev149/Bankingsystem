package com.bankdemo.staff;

import com.bankdemo.audit.AuditService;
import com.bankdemo.common.ApiException;
import com.bankdemo.common.AuthUser;
import com.bankdemo.notification.NotificationService;
import com.bankdemo.staff.StaffDtos.PromoteRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class StaffService {
    private final EmployeeRepository employees;
    private final PromotionRepository promotions;
    private final NotificationService notifications;
    private final AuditService audit;

    public StaffService(EmployeeRepository employees, PromotionRepository promotions,
                        NotificationService notifications, AuditService audit) {
        this.employees = employees;
        this.promotions = promotions;
        this.notifications = notifications;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<EmployeeDto> list() {
        return employees.listAll();
    }

    @Transactional(readOnly = true)
    public EmployeeDto me(AuthUser actor) {
        return employees.findDtoByUserId(actor.id()).orElseThrow(() -> ApiException.notFound("No employee record for you"));
    }

    @Transactional(readOnly = true)
    public List<Promotion> promotionsOf(Long employeeId) {
        return promotions.findByEmployeeIdOrderByIdDesc(employeeId);
    }

    @Transactional
    public EmployeeDto promote(AuthUser manager, Long employeeId, PromoteRequest request) {
        Employee employee = employees.findById(employeeId)
                .orElseThrow(() -> ApiException.notFound("Employee not found"));
        if (employee.getUserId().equals(manager.id())) throw ApiException.forbidden("You cannot promote yourself");
        Promotion promotion = new Promotion();
        promotion.setEmployeeId(employee.getId());
        promotion.setOldTitle(employee.getJobTitle());
        promotion.setNewTitle(request.newTitle());
        promotion.setOldSalary(employee.getSalary());
        promotion.setNewSalary(request.newSalary());
        promotion.setBonus(request.bonus() == null ? BigDecimal.ZERO : request.bonus());
        promotion.setPromotedBy(manager.id());
        promotions.save(promotion);
        employee.setJobTitle(request.newTitle());
        employee.setSalary(request.newSalary());
        notifications.notify(employee.getUserId(), "You have been promoted to " + request.newTitle() + ".");
        audit.log(manager.username(), "EMPLOYEE_PROMOTED", "Employee", String.valueOf(employee.getId()),
                promotion.getOldTitle() + " -> " + promotion.getNewTitle());
        return employees.findDtoById(employee.getId()).orElseThrow();
    }
}