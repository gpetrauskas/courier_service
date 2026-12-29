package gytis.courier.config;

import gytis.courier.adapter.out.persistence.delivery.DeliveryOptionJpaEntity;
import gytis.courier.adapter.out.persistence.delivery.DeliveryOptionJpaRepository;
import gytis.courier.adapter.out.persistence.outbox.OutboxScheduler;
import gytis.courier.adapter.out.persistence.person.admin.AdminJpaEntity;
import gytis.courier.adapter.out.persistence.person.common.PersonJpaEntity;
import gytis.courier.adapter.out.persistence.person.common.PersonJpaRepository;
import gytis.courier.adapter.out.persistence.person.courier.CourierJpaEntity;
import gytis.courier.adapter.out.persistence.person.user.UserJpaEntity;
import gytis.courier.application.command.*;
import gytis.courier.application.common.PageQuery;
import gytis.courier.application.common.PageQueryDirection;
import gytis.courier.application.common.PageResult;
import gytis.courier.application.port.in.address.AddressQueryUseCase;
import gytis.courier.application.port.in.order.OrderQueryUseCase;
import gytis.courier.application.port.in.order.PlaceOrderUseCase;
import gytis.courier.application.port.in.payment.PayUseCase;
import gytis.courier.application.port.in.paymentmethod.PaymentMethodQueryUseCase;
import gytis.courier.application.port.in.task.AdminTaskCommandUseCase;
import gytis.courier.application.port.in.task.CourierTaskCommandUseCase;
import gytis.courier.application.port.in.task.CourierTaskQueryUseCase;
import gytis.courier.application.port.in.ticket.TicketCommandUseCase;
import gytis.courier.application.readmodel.address.AddressReadModel;
import gytis.courier.application.readmodel.order.OrderForTaskReadModel;
import gytis.courier.application.readmodel.task.CTaskReadModel;
import gytis.courier.application.service.order.AddressInput;
import gytis.courier.application.service.task.UpdateItemStatusCommand;
import gytis.courier.domain.order.ParcelStatus;
import gytis.courier.application.command.PlaceOrderCommand;
import gytis.courier.domain.person.Role;
import gytis.courier.domain.task.TaskType;
import gytis.courier.domain.ticket.TicketPriority;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private PlaceOrderUseCase placeOrderUseCase;
    @Autowired
    private DeliveryOptionJpaRepository optionJpaRepository;
    @Autowired
    private PayUseCase pay;
    @Autowired
    private PersonJpaRepository personJpaRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private PaymentMethodQueryUseCase paymentMethodQuery;
    @Autowired
    private AddressQueryUseCase addressQuery;
    @Autowired
    private AdminTaskCommandUseCase adminTaskCommandUseCase;
    @Autowired
    CourierTaskQueryUseCase courierTaskQuery;
    @Autowired
    CourierTaskCommandUseCase courierTaskCommand;
    @Autowired
    private OrderQueryUseCase orderQueryUseCase;
    @Autowired
    private OutboxScheduler outboxScheduler;
    @Autowired
    private TicketCommandUseCase ticketUseCase;
    private Long weightOptionId;
    private Long sizeOptionId;
    private Long deliveryOptionId;
    private Long userId;
    private Long courierId;
    private Long adminId;
    private Long paidOrder1;
    private Long paidOrder2;
    @Value("${demo.mode}")
    private boolean demoMode;

    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) throws Exception {
        // check if db is empty (via delivery options)
        if (optionJpaRepository.count() == 0) {

            // create inital options to chose
            seedOptions();
            // create initial accounts (admin, courier and user)
            seedAccounts();
            // create initial orders, addresses and payment method. pay for the order
            seedOrders();
            // create task, assign courier, update items/task, check in, complete task
            seedTasks();
            // user create a test ticket. comment on it. admin replay
            seedTickets();
        }
    }

    @Scheduled(fixedRate = 12, timeUnit = TimeUnit.HOURS, initialDelay = 12)
    public void resetAndReseed() {
        if (!demoMode) {
            return;
        }

        wipeDatabase();

        try {
            run();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void wipeDatabase() {
        transactionTemplate.executeWithoutResult(t -> {
            List<String> tables = jdbcTemplate.queryForList(
                    "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE();",
                    String.class
            );

            jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 0");
            for (String table : tables) {
                System.out.println("deleting table: " + table);
                jdbcTemplate.execute("TRUNCATE TABLE `" + table + "`");
                System.out.println(table + " deleted");
            }

            jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 1");
        });
    }


    private void seedTickets() {
        // user creates a ticket
        // set title, main message, and initial priority
        Long ticketId = createTicket(
                "Demo Ticket Title",
                "Demo ticket content: This is a sample support request created to demonstrate the ticketing workflow. " +
                        "Feel free to change the priority, post a test reply " +
                        "to see the real-time updates.",
                TicketPriority.LOW
        );

        // user comment on ticket
        // author data taken from @AuthenticationPrincipal
        addTicketComment(ticketId, userId, "Vardenis Pavardenis", "USER", "first");

        // admin response
        addTicketComment(ticketId, adminId, "Jonas Jonaitis", "ADMIN", "that was fast");
    }

    private void addTicketComment(Long ticketId, Long personId, String personName, String role, String message) {
        AddTicketCommentCommand c = new AddTicketCommentCommand(ticketId, personId, personName, role, message);
        ticketUseCase.addComment(c);
    }

    private Long createTicket(String title, String content, TicketPriority priority) {
        CreateTicketCommand command = new CreateTicketCommand(title, content, priority, userId);
        return ticketUseCase.create(command);
    }

    private void seedTasks() {
        PageQuery pageQuery = new PageQuery(0, 5, "id", PageQueryDirection.DESC);
        PageResult<OrderForTaskReadModel> result = orderQueryUseCase.getAllByTaskType(pageQuery, TaskType.PICKUP);
        List<Long> firstList = List.of(result.data().getFirst().parcelId());
        List<Long> secondList = List.of(result.data().get(1).parcelId());


        // create PICKUP task and assign courier with 1 parcel from a firstList.
        Long taskId = createTaskAndAssignCourier(adminId, courierId, TaskType.PICKUP, firstList);
        // courier successfully pickups parcel and update task item status.
        // if all items in the task is in final state - Task status is changed to returning_to_station
        courierUpdateItems(courierId, taskId);
        // courier back to station and checks in
        courierCheckIn(taskId, courierId);
        // admin makes sure all is fine and completes the task, courier become free
        adminConfirmsCheckedInTask(taskId);

        // create and assign new task
        createTaskAndAssignCourier(adminId, courierId, TaskType.PICKUP, secondList);

    }

    private void adminConfirmsCheckedInTask(Long taskId) {
        adminTaskCommandUseCase.complete(taskId);
    }

    private void courierCheckIn(Long taskId, Long courierId) {
        courierTaskCommand.checkIn(taskId, courierId);
    }

    private void courierUpdateItems(Long courierId, Long taskId) {
        CTaskReadModel task = courierTaskQuery.getCurrentTask(taskId, courierId);

        UpdateItemStatusCommand c = new UpdateItemStatusCommand(courierId, taskId, task.items().getFirst().id(), ParcelStatus.PICKED_UP);
        courierTaskCommand.updateItemStatus(c);
    }

    private Long createTaskAndAssignCourier(Long adminId, Long courierId, TaskType taskType, List<Long> list) {
        adminTaskCommandUseCase.createTask(new CreateTaskCommand(adminId, courierId, taskType, list));
        return courierTaskQuery.getAllAssigned(courierId).data().getFirst().taskId();}

    private void seedOrders() {
        AddressInput sender = new AddressInput("Vardenis Pavardenis", "Vardenio g.", "1", "20",
                "Klaipeda", "12345", "12345678");
        AddressInput recipient = new AddressInput("Jonas Jonaitis", "Jonaicio g.", "3", null,
                "Klaipeda", "54321", "87654321");

        // paid with new CREDIT CARD which get saved. Addresses also saved
        paidOrder1 = placeOrder(userId, null, null, sender, recipient, "books. door code: 123",
                weightOptionId, sizeOptionId, deliveryOptionId);
        pay(userId, paidOrder1, null, newCard(), "123");

        // retrieve saved ids for card and addresses
        Long savedCardId = findSavedCard(userId);
        Long savedSenderAddressId = findSavedAddress(userId).getFirst().id();
        Long savedRecipientAddressId = findSavedAddress(userId).getLast().id();

        // paid with saved card and addresses
        paidOrder2 = placeOrder(userId, savedSenderAddressId, savedRecipientAddressId, null, null, "clothes. door code: 123",
                weightOptionId, sizeOptionId, deliveryOptionId);
        pay(userId, paidOrder2, savedCardId, null, "123");

        // not paid order, pending
        Long pendingOrder = placeOrder(userId, savedSenderAddressId, savedRecipientAddressId, null, null, "gift",
                weightOptionId, sizeOptionId, deliveryOptionId);

        // process pending outbox executions. parcels and order statuses must be updated before the admin creates a task
        outboxScheduler.execute();

    }

    private List<AddressReadModel> findSavedAddress(Long userId) {
        return addressQuery.getAllMyAddresses(userId);
    }

    private Long findSavedCard(Long userId) {
        return paymentMethodQuery.savedMethods(userId).getFirst().id();
    }

    private PaymentMethodCommand newCard() {
        return new CreditCardCommand("1111222233334444", "Vardenis Pavardenis", "12/29", true);
    }

    private void seedOptions() {
        weightOptionId = createOption("medium_weight", "max 15kg", BigDecimal.valueOf(7.50), false).getId();
        sizeOptionId = createOption("small_size", "L60 x W35 x H8 cm", BigDecimal.valueOf(2), false).getId();
        deliveryOptionId = createOption("standard", "2-3 business days", BigDecimal.valueOf(7.50), false).getId();

        System.out.println("Initial weight/size/delivery options created");
    }

    private void seedAccounts() {
        String encodedPassword = passwordEncoder.encode("pass123");

        adminId = createPerson("Jonas Jonaitis", "admin@example.com", encodedPassword, Role.ADMIN).getId();
        courierId = createPerson("Petras Petraitis", "courier@example.com", encodedPassword, Role.COURIER).getId();
        userId = createPerson("Vardenis Pavardenis", "user@example.com", encodedPassword, Role.USER).getId();

        System.out.println("Initial accounts created");
    }


    private PersonJpaEntity createPerson(String name, String email, String encodedPass, Role role) {
        return personJpaRepository.save(switch (role) {
            case ADMIN -> new AdminJpaEntity(name, email, encodedPass);
            case USER -> new UserJpaEntity(name, email, encodedPass);
            case COURIER -> new CourierJpaEntity(name, email, encodedPass);
        });
    }

    private Long placeOrder(Long userId, Long senderId, Long recipientId, AddressInput sender, AddressInput recipient,
                                   String parcelContents, Long weightId, Long dimensionsId, Long preferenceId) {
        PlaceOrderCommand c = new PlaceOrderCommand(userId, senderId, recipientId, sender, recipient, parcelContents, weightId, dimensionsId, preferenceId);
        return placeOrderUseCase.placeOrder(c);
    }

    //creating size, weight and delivery options thru jpa avoiding whole logic
    private DeliveryOptionJpaEntity createOption(String optionName, String description, BigDecimal price, boolean isDisabled) {
        DeliveryOptionJpaEntity d = new DeliveryOptionJpaEntity();
        d.setName(optionName);
        d.setDescription(description);
        d.setPrice(price);
        d.setDisabled(isDisabled);

        return optionJpaRepository.save(d);
    }


    private void pay(Long userId, Long orderId, Long existingPaymentMethodId, PaymentMethodCommand newPaymentMethod, String cvc) {
        PaymentCommand c = new PaymentCommand(userId, orderId, existingPaymentMethodId, newPaymentMethod, cvc);
        pay.pay(c);
    }

}
