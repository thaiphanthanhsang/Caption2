package eiu.officehours.web;

import eiu.officehours.application.booking.*;
import eiu.officehours.application.booking.port.*;
import eiu.officehours.infrastructure.booking.*;

import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import tools.jackson.databind.ObjectMapper;

import java.time.*;

@Configuration
public class Wiring {
    @Bean
    Transactions transactions(PlatformTransactionManager manager) {
        return new SpringTransactions(new TransactionTemplate(manager));
    }

    @Bean
    BookingGateway gateway(NamedParameterJdbcTemplate jdbc, ObjectMapper json, Clock clock) {
        return new JdbcBookingGateway(jdbc, json, clock, ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    @Bean
    ConfirmBooking confirm(Transactions tx, BookingGateway gateway, Clock clock) {
        return new ConfirmBooking(tx, gateway, clock);
    }
}
