package com.tilingroofing.service;

import com.tilingroofing.domain.entity.Booking;
import com.tilingroofing.domain.entity.User;
import com.tilingroofing.domain.enums.JobSize;
import com.tilingroofing.domain.enums.TimeSlot;
import com.tilingroofing.domain.repository.BookingRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.javamail.JavaMailSender;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.StringTemplateResolver;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmailServiceImplTest {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final SpringTemplateEngine templateEngine = new SpringTemplateEngine();
    private final BookingRepository bookingRepository = mock(BookingRepository.class);
    private final NotificationSettingsService notificationSettings = mock(NotificationSettingsService.class);
    private Booking booking;

    @BeforeEach
    void setUp() {
        when(mailSender.createMimeMessage()).thenAnswer(invocation -> new MimeMessage((Session) null));
        templateEngine.setTemplateResolver(new StringTemplateResolver());
        booking = Booking.builder()
                .id(1L)
                .bookingRef("BK-1")
                .serviceId("bathroom")
                .jobSize(JobSize.values()[0])
                .timeSlot(TimeSlot.values()[0])
                .preferredDate(LocalDate.now().plusDays(3))
                .suburb("Perth")
                .postcode("6000")
                .user(User.builder().email("customer@example.com").name("Customer").build())
                .build();
        when(bookingRepository.findByIdWithUser(1L)).thenReturn(Optional.of(booking));
        when(notificationSettings.isEmailEnabled()).thenReturn(true);
    }

    private InternetAddress sentFrom() throws Exception {
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        return (InternetAddress) captor.getValue().getFrom()[0];
    }

    @Test
    void emailsAreSentFromTheMailboxUnderTheBusinessName() throws Exception {
        EmailServiceImpl service = new EmailServiceImpl(templateEngine, mailSender, bookingRepository,
                "admin@example.com", "cas@dcpl.bt", "Foskong Tiling and Construction", notificationSettings);

        service.sendCustomerConfirmation(booking);

        InternetAddress from = sentFrom();
        assertThat(from.getAddress()).isEqualTo("cas@dcpl.bt");
        assertThat(from.getPersonal()).isEqualTo("Foskong Tiling and Construction");
    }

    @Test
    void adminNotificationUsesTheSameSender() throws Exception {
        EmailServiceImpl service = new EmailServiceImpl(templateEngine, mailSender, bookingRepository,
                "admin@example.com", "cas@dcpl.bt", "Foskong Tiling and Construction", notificationSettings);

        service.sendAdminNotification(booking);

        InternetAddress from = sentFrom();
        assertThat(from.getAddress()).isEqualTo("cas@dcpl.bt");
        assertThat(from.getPersonal()).isEqualTo("Foskong Tiling and Construction");
    }

    @Test
    void blankSenderNameFallsBackToAddressOnly() throws Exception {
        EmailServiceImpl service = new EmailServiceImpl(templateEngine, mailSender, bookingRepository,
                "admin@example.com", "cas@dcpl.bt", "", notificationSettings);

        service.sendCustomerConfirmation(booking);

        InternetAddress from = sentFrom();
        assertThat(from.getAddress()).isEqualTo("cas@dcpl.bt");
        assertThat(from.getPersonal()).isNull();
    }

    @Test
    void noEmailsAreSentWhileNotificationsAreSwitchedOff() {
        when(notificationSettings.isEmailEnabled()).thenReturn(false);
        EmailServiceImpl service = new EmailServiceImpl(templateEngine, mailSender, bookingRepository,
                "admin@example.com", "cas@dcpl.bt", "Foskong Tiling and Construction", notificationSettings);

        service.sendCustomerConfirmation(booking);
        service.sendAdminNotification(booking);
        service.sendStatusUpdateEmail(booking);

        verify(mailSender, never()).send(any(MimeMessage.class));
    }
}
