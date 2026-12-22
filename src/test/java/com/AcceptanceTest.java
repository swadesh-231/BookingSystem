package com;

import com.config.MutableClock;
import com.config.MutableClockConfig;
import com.config.PostgresTestConfig;
import com.entity.enums.BookingStatus;
import com.entity.enums.Role;
import com.security.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestConfig.class, MutableClockConfig.class})
public abstract class AcceptanceTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    private JwtService jwtService;

    @AfterEach
    void resetSharedState() {
        jdbc.execute("truncate table users cascade");
        clock.reset();
    }

    protected Long createUser(String name, Role... roles) {
        Long id = jdbc.queryForObject("""
                insert into users (name, email, password) values (?, lower(?) || '@example.com', 'hash') returning id""",
                Long.class, name, name);
        jdbc.update("insert into user_roles (user_id, role) values (?, 'GUEST')", id);
        for (Role role : roles) {
            jdbc.update("insert into user_roles (user_id, role) values (?, ?) on conflict do nothing", id, role.name());
        }
        return id;
    }

    protected Long createHotel(Long ownerId, String city, boolean active) {
        return jdbc.queryForObject("""
                insert into hotels (owner_id, name, city, active, created_at, updated_at)
                values (?, 'Sea View', ?, ?, now(), now()) returning id""", Long.class, ownerId, city, active);
    }

    protected Long createRoom(Long hotelId, String basePrice, int totalCount) {
        return jdbc.queryForObject("""
                insert into rooms (hotel_id, type, base_price, total_count, capacity, created_at, updated_at)
                values (?, 'Deluxe', ?::numeric, ?, 2, now(), now()) returning id""",
                Long.class, hotelId, basePrice, totalCount);
    }

    protected Long createBooking(Long userId, Long roomId, BookingStatus status,
                                 LocalDate checkIn, LocalDate checkOut, int roomsCount) {
        return jdbc.queryForObject("""
                insert into bookings (hotel_id, room_id, user_id, rooms_count, check_in_date, check_out_date,
                                      booking_status, amount, created_at, updated_at)
                select hotel_id, id, ?, ?, ?, ?, ?, 1000, now(), now() from rooms where id = ? returning id""",
                Long.class, userId, roomsCount, checkIn, checkOut, status.name(), roomId);
    }

    protected ResultActions callAs(Long userId, HttpMethod method, String path) throws Exception {
        return callAs(userId, method, path, null);
    }

    protected ResultActions callAs(Long userId, HttpMethod method, String path, String body) throws Exception {
        var builder = request(method, path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.createAccessToken(userId));
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(builder);
    }
}
