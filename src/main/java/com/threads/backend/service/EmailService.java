
package com.threads.backend.service;

import java.io.UnsupportedEncodingException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import com.threads.backend.dto.OrderResponseDTO;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    @Value("${threads.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    // Sends a premium welcome email to a new customer.
    public void sendWelcomeEmail(String to, String customerName) {

        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    message, true, "UTF-8");

            String safeName = HtmlUtils.htmlEscape(customerName);
            String safeUrl = HtmlUtils.htmlEscape(frontendUrl);

            String html = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <meta charset="UTF-8">
                        <meta name="viewport"
                              content="width=device-width, initial-scale=1.0">
                        <meta name="color-scheme" content="light">
                    </head>

                    <body style="margin:0;padding:0;
                                 background-color:#F5F0E8;
                                 font-family:'DM Sans',Arial,sans-serif;
                                 color:#29251F;">

                        <table width="100%%" cellpadding="0" cellspacing="0"
                               border="0"
                               style="background-color:#F5F0E8;
                                      padding:35px 12px;">

                            <tr>
                                <td align="center">

                                    <table width="600" cellpadding="0"
                                           cellspacing="0" border="0"
                                           style="width:100%%;
                                                  max-width:600px;
                                                  background-color:#FFFFFF;">

                                        <!-- BRAND HEADER -->
                                        <tr>
                                            <td align="center"
                                                style="background-color:#29251F;
                                                       padding:42px 24px 38px;">

                                                <h1 style="margin:0;
                                                           color:#F5F0E8;
                                                           font-family:'Cormorant Garamond',
                                                           Georgia,serif;
                                                           font-size:42px;
                                                           font-weight:500;
                                                           letter-spacing:7px;">
                                                    THREADS
                                                </h1>

                                                <p style="margin:10px 0 0;
                                                          color:#C5AD91;
                                                          font-family:'DM Sans',
                                                          Arial,sans-serif;
                                                          font-size:9px;
                                                          letter-spacing:2.5px;">
                                                    MADE WITH CARE. WORN WITH CONFIDENCE.
                                                </p>

                                            </td>
                                        </tr>

                                        <!-- WELCOME CONTENT -->
                                        <tr>
                                            <td style="padding:52px 42px 24px;
                                                       background-color:#FFFFFF;">

                                                <p style="margin:0 0 20px;
                                                          color:#705B46;
                                                          font-size:10px;
                                                          font-weight:bold;
                                                          letter-spacing:2px;">
                                                    A WELCOME FROM THREADS
                                                </p>

                                                <h2 style="margin:0 0 16px;
                                                           color:#29251F;
                                                           font-family:'Cormorant Garamond',
                                                           Georgia,serif;
                                                           font-size:38px;
                                                           line-height:1.15;
                                                           font-weight:500;">
                                                    Welcome to THREADS.
                                                </h2>

                                                <p style="margin:0 0 18px;
                                                          color:#39342E;
                                                          font-size:14px;
                                                          line-height:1.9;">
                                                    Hello <strong>NAME_PLACEHOLDER</strong>,
                                                </p>

                                                <p style="margin:0;
                                                          color:#66605A;
                                                          font-size:13px;
                                                          line-height:2;">
                                                    We're delighted to have you with us.
                                                    Discover thoughtfully designed clothing,
                                                    considered details and comfortable fits
                                                    made to become part of your everyday style.
                                                </p>

                                                <p style="margin:25px 0 0;
                                                          color:#705B46;
                                                          font-family:'Cormorant Garamond',
                                                          Georgia,serif;
                                                          font-size:25px;
                                                          font-style:italic;">
                                                    Less ordinary. More you.
                                                </p>

                                            </td>
                                        </tr>

                                        <!-- COLLECTION IMAGE-STYLE PANEL -->
                                        <tr>
                                            <td style="padding:15px 42px 10px;">

                                                <table width="100%%" cellpadding="0"
                                                       cellspacing="0" border="0"
                                                       style="background-color:#F5F0E8;">

                                                    <tr>
                                                        <td align="center"
                                                            style="padding:27px 20px;">

                                                            <p style="margin:0 0 8px;
                                                                      color:#705B46;
                                                                      font-size:9px;
                                                                      letter-spacing:2px;">
                                                                THE THREADS EDIT
                                                            </p>

                                                            <p style="margin:0;
                                                                      color:#29251F;
                                                                      font-family:'Cormorant Garamond',
                                                                      Georgia,serif;
                                                                      font-size:24px;
                                                                      line-height:1.4;">
                                                                Thoughtful pieces.
                                                                Timeless confidence.
                                                            </p>

                                                        </td>
                                                    </tr>

                                                </table>

                                            </td>
                                        </tr>

                                        <!-- SHOPPING BUTTON -->
                                        <tr>
                                            <td align="center"
                                                style="padding:25px 32px 48px;">

                                                <table cellpadding="0"
                                                       cellspacing="0" border="0">
                                                    <tr>
                                                        <td align="center"
                                                            bgcolor="#705B46"
                                                            style="background-color:#705B46;
                                                                   padding:17px 34px;">

                                                            <a href="URL_PLACEHOLDER"
                                                               style="display:inline-block;
                                                                      color:#FFFFFF;
                                                                      text-decoration:none;
                                                                      font-family:'DM Sans',
                                                                      Arial,sans-serif;
                                                                      font-size:11px;
                                                                      font-weight:bold;
                                                                      letter-spacing:1.8px;">
                                                                EXPLORE THE COLLECTION
                                                            </a>

                                                        </td>
                                                    </tr>
                                                </table>

                                            </td>
                                        </tr>

                                        <!-- FOOTER -->
                                        <tr>
                                            <td align="center"
                                                style="background-color:#F5F0E8;
                                                       padding:29px 24px 27px;">

                                                <h2 style="margin:0;
                                                           color:#29251F;
                                                           font-family:'Cormorant Garamond',
                                                           Georgia,serif;
                                                           font-size:27px;
                                                           font-weight:500;
                                                           letter-spacing:5px;">
                                                    THREADS
                                                </h2>

                                                <p style="margin:7px 0 0;
                                                          color:#705B46;
                                                          font-size:9px;
                                                          letter-spacing:1.8px;">
                                                    YOUR STYLE. YOUR STORY.
                                                </p>

                                                <p style="margin:18px 0 0;
                                                          color:#888078;
                                                          font-size:10px;
                                                          line-height:1.7;">
                                                    You're receiving this email because
                                                    you created a THREADS account.
                                                </p>

                                            </td>
                                        </tr>

                                    </table>

                                </td>
                            </tr>
                        </table>

                    </body>
                    </html>
                    """;

            html = html.replace("NAME_PLACEHOLDER", safeName)
                    .replace("URL_PLACEHOLDER", safeUrl);

            String plainText = """
                    Hello %s,

                    Welcome to THREADS!

                    We're delighted to have you with us.
                    Discover thoughtfully designed clothing,
                    considered details and comfortable fits.

                    Less ordinary. More you.

                    Explore the collection:
                    %s

                    YOUR STYLE. YOUR STORY.
                    """.formatted(customerName, frontendUrl);

            helper.setFrom(senderEmail, "THREADS");
            helper.setTo(to);
            helper.setSubject("Welcome to THREADS | Your style. Your story.");
            helper.setText(plainText, html);

            mailSender.send(message);

        } catch (MessagingException | MailException
                | UnsupportedEncodingException exception) {

            throw new IllegalStateException(
                    "Unable to send THREADS welcome email", exception);
        }
    }

    // Sends a premium order confirmation email after successful checkout.
    public void sendOrderConfirmationEmail(
            String to,
            String customerName,
            OrderResponseDTO order) {

        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    message, true, "UTF-8");

            String safeName = HtmlUtils.htmlEscape(customerName);
            String safeOrderNumber = HtmlUtils.htmlEscape(order.getOrderNumber());
            String safeStatus = HtmlUtils.htmlEscape(order.getStatus());
            String safePaymentMethod = HtmlUtils.htmlEscape(order.getPaymentMethod());
            String safePaymentStatus = HtmlUtils.htmlEscape(order.getPaymentStatus());

            String safeAddress = HtmlUtils.htmlEscape(
                    order.getShippingAddress()).replace("\n", "<br>");

            String safePhone = HtmlUtils.htmlEscape(order.getContactPhone());

            String orderDate = order.getCreatedAt().format(
                    DateTimeFormatter.ofPattern(
                            "dd MMMM yyyy, hh:mm a", Locale.ENGLISH));

            StringBuilder itemRows = new StringBuilder();
            StringBuilder plainItems = new StringBuilder();

            // Builds the order item rows.
            for (OrderResponseDTO.OrderItemResponse item : order.getItems()) {

                String safeProductName =
                        HtmlUtils.htmlEscape(item.getProductName());

                String safeSize =
                        HtmlUtils.htmlEscape(item.getSize());

                itemRows.append("""
                        <tr>
                            <td style="padding:16px 8px;
                                       border-bottom:1px solid #EAE4DB;
                                       color:#29251F;
                                       font-size:13px;
                                       line-height:1.7;">
                                <strong>%s</strong><br>
                                <span style="color:#888078;font-size:11px;">
                                    SIZE: %s &nbsp; | &nbsp; QTY: %d
                                </span>
                            </td>

                            <td align="right"
                                style="padding:16px 8px;
                                       border-bottom:1px solid #EAE4DB;
                                       color:#55504A;
                                       font-size:12px;
                                       white-space:nowrap;">
                                ₹%s
                            </td>

                            <td align="right"
                                style="padding:16px 8px;
                                       border-bottom:1px solid #EAE4DB;
                                       color:#29251F;
                                       font-size:12px;
                                       font-weight:bold;
                                       white-space:nowrap;">
                                ₹%s
                            </td>
                        </tr>
                        """.formatted(
                        safeProductName,
                        safeSize,
                        item.getQuantity(),
                        item.getUnitPrice().toPlainString(),
                        item.getSubtotal().toPlainString()
                ));

                plainItems.append(
                        item.getProductName()
                        + " | Size: " + item.getSize()
                        + " | Quantity: " + item.getQuantity()
                        + " | Unit Price: ₹" + item.getUnitPrice()
                        + " | Subtotal: ₹" + item.getSubtotal()
                        + "\n"
                );
            }

            // Main order confirmation email layout.
            String html = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <meta charset="UTF-8">
                        <meta name="viewport"
                              content="width=device-width, initial-scale=1.0">
                        <meta name="color-scheme" content="light">
                    </head>

                    <body style="margin:0;padding:0;
                                 background-color:#F5F0E8;
                                 font-family:'DM Sans',Arial,sans-serif;
                                 color:#29251F;">

                        <table width="100%%" cellpadding="0" cellspacing="0"
                               border="0"
                               style="background-color:#F5F0E8;
                                      padding:35px 12px;">

                            <tr>
                                <td align="center">

                                    <table width="600" cellpadding="0"
                                           cellspacing="0" border="0"
                                           style="width:100%%;
                                                  max-width:600px;
                                                  background-color:#FFFFFF;">

                                        <!-- BRAND HEADER -->
                                        <tr>
                                            <td align="center"
                                                style="background-color:#29251F;
                                                       padding:36px 24px 32px;">

                                                <h1 style="margin:0;
                                                           color:#F5F0E8;
                                                           font-family:'Cormorant Garamond',
                                                           Georgia,serif;
                                                           font-size:40px;
                                                           font-weight:500;
                                                           letter-spacing:7px;">
                                                    THREADS
                                                </h1>

                                                <p style="margin:9px 0 0;
                                                          color:#C5AD91;
                                                          font-size:9px;
                                                          letter-spacing:2.2px;">
                                                    MADE WITH CARE. WORN WITH CONFIDENCE.
                                                </p>

                                            </td>
                                        </tr>

                                        <!-- ORDER INTRODUCTION -->
                                        <tr>
                                            <td style="padding:42px 38px 22px;">

                                                <p style="margin:0 0 15px;
                                                          color:#705B46;
                                                          font-size:10px;
                                                          font-weight:bold;
                                                          letter-spacing:2px;">
                                                    ORDER CONFIRMATION
                                                </p>

                                                <h2 style="margin:0 0 15px;
                                                           color:#29251F;
                                                           font-family:'Cormorant Garamond',
                                                           Georgia,serif;
                                                           font-size:36px;
                                                           line-height:1.2;
                                                           font-weight:500;">
                                                    Your order is received.
                                                </h2>

                                                <p style="margin:0;
                                                          color:#66605A;
                                                          font-size:13px;
                                                          line-height:1.9;">
                                                    Hello <strong>%s</strong>,
                                                    thank you for choosing THREADS.
                                                    We're getting your order ready
                                                    with care.
                                                </p>

                                            </td>
                                        </tr>

                                        <!-- ORDER INFORMATION -->
                                        <tr>
                                            <td style="padding:10px 38px 25px;">

                                                <table cellpadding="0"
                                                       cellspacing="0" border="0"
                                                       style="font-size:12px;
                                                              line-height:1.9;
                                                              color:#55504A;
                                                              border-collapse:collapse;">

                                                    <tr>
                                                        <td style="padding:4px 18px 4px 0;
                                                                   white-space:nowrap;">
                                                            <strong>Order Number</strong>
                                                        </td>
                                                        <td style="padding:4px 0;
                                                                   color:#705B46;
                                                                   font-weight:bold;">
                                                            %s
                                                        </td>
                                                    </tr>

                                                    <tr>
                                                        <td style="padding:4px 18px 4px 0;
                                                                   white-space:nowrap;">
                                                            <strong>Order Date</strong>
                                                        </td>
                                                        <td style="padding:4px 0;">
                                                            %s
                                                        </td>
                                                    </tr>

                                                    <tr>
                                                        <td style="padding:4px 18px 4px 0;
                                                                   white-space:nowrap;">
                                                            <strong>Order Status</strong>
                                                        </td>
                                                        <td style="padding:4px 0;">
                                                            %s
                                                        </td>
                                                    </tr>

                                                    <tr>
                                                        <td style="padding:4px 18px 4px 0;
                                                                   white-space:nowrap;">
                                                            <strong>Payment Method</strong>
                                                        </td>
                                                        <td style="padding:4px 0;">
                                                            %s
                                                        </td>
                                                    </tr>

                                                    <tr>
                                                        <td style="padding:4px 18px 4px 0;
                                                                   white-space:nowrap;">
                                                            <strong>Payment Status</strong>
                                                        </td>
                                                        <td style="padding:4px 0;">
                                                            %s
                                                        </td>
                                                    </tr>

                                                </table>

                                            </td>
                                        </tr>

                                        <!-- ORDER SUMMARY -->
                                        <tr>
                                            <td style="padding:10px 38px 30px;">

                                                <h3 style="margin:0 0 16px;
                                                           color:#29251F;
                                                           font-family:'Cormorant Garamond',
                                                           Georgia,serif;
                                                           font-size:25px;
                                                           font-weight:500;
                                                           letter-spacing:1px;">
                                                    Order Summary
                                                </h3>

                                                <table width="100%%" cellpadding="0"
                                                       cellspacing="0" border="0"
                                                       style="font-size:11px;
                                                              color:#29251F;
                                                              border-collapse:collapse;">

                                                    <tr>
                                                        <th align="left"
                                                            style="padding:11px 8px;
                                                                   border-top:1px solid #C9B69C;
                                                                   border-bottom:1px solid #C9B69C;
                                                                   color:#705B46;
                                                                   font-size:9px;
                                                                   letter-spacing:1px;">
                                                            ITEM
                                                        </th>

                                                        <th align="right"
                                                            style="padding:11px 8px;
                                                                   border-top:1px solid #C9B69C;
                                                                   border-bottom:1px solid #C9B69C;
                                                                   color:#705B46;
                                                                   font-size:9px;
                                                                   letter-spacing:1px;
                                                                   white-space:nowrap;">
                                                            UNIT PRICE
                                                        </th>

                                                        <th align="right"
                                                            style="padding:11px 8px;
                                                                   border-top:1px solid #C9B69C;
                                                                   border-bottom:1px solid #C9B69C;
                                                                   color:#705B46;
                                                                   font-size:9px;
                                                                   letter-spacing:1px;
                                                                   white-space:nowrap;">
                                                            SUBTOTAL
                                                        </th>
                                                    </tr>

                                                    %s

                                                    <tr>
                                                        <td colspan="2"
                                                            style="padding:19px 8px;
                                                                   border-top:1px solid #C9B69C;
                                                                   color:#29251F;
                                                                   font-size:12px;
                                                                   font-weight:bold;
                                                                   letter-spacing:1px;">
                                                            TOTAL
                                                        </td>

                                                        <td align="right"
                                                            style="padding:19px 8px;
                                                                   border-top:1px solid #C9B69C;
                                                                   color:#705B46;
                                                                   font-size:15px;
                                                                   font-weight:bold;
                                                                   white-space:nowrap;">
                                                            ₹%s
                                                        </td>
                                                    </tr>

                                                </table>

                                            </td>
                                        </tr>

                                        <!-- DELIVERY ADDRESS -->
                                        <tr>
                                            <td style="padding:0 38px 38px;">

                                                <h3 style="margin:0 0 15px;
                                                           color:#29251F;
                                                           font-family:'Cormorant Garamond',
                                                           Georgia,serif;
                                                           font-size:25px;
                                                           font-weight:500;
                                                           letter-spacing:1px;">
                                                    Delivery Details
                                                </h3>

                                                <table width="100%%" cellpadding="0"
                                                       cellspacing="0" border="0"
                                                       style="background-color:#F5F0E8;">

                                                    <tr>
                                                        <td style="padding:20px;
                                                                   color:#55504A;
                                                                   font-size:12px;
                                                                   line-height:1.9;">

                                                            <strong style="color:#29251F;">
                                                                Shipping Address
                                                            </strong>
                                                            <br>
                                                            %s

                                                            <p style="margin:12px 0 0;">
                                                                <strong style="color:#29251F;">
                                                                    Contact:
                                                                </strong>
                                                                %s
                                                            </p>

                                                        </td>
                                                    </tr>

                                                </table>

                                            </td>
                                        </tr>

                                        <!-- CLOSING MESSAGE -->
                                        <tr>
                                            <td align="center"
                                                style="padding:0 30px 38px;">

                                                <p style="margin:0;
                                                          color:#705B46;
                                                          font-family:'Cormorant Garamond',
                                                          Georgia,serif;
                                                          font-size:24px;
                                                          font-style:italic;">
                                                    Thank you for being part of THREADS.
                                                </p>

                                            </td>
                                        </tr>

                                        <!-- FOOTER -->
                                        <tr>
                                            <td align="center"
                                                style="background-color:#29251F;
                                                       padding:28px 24px 26px;">

                                                <h2 style="margin:0;
                                                           color:#F5F0E8;
                                                           font-family:'Cormorant Garamond',
                                                           Georgia,serif;
                                                           font-size:27px;
                                                           font-weight:500;
                                                           letter-spacing:5px;">
                                                    THREADS
                                                </h2>

                                                <p style="margin:8px 0 0;
                                                          color:#C5AD91;
                                                          font-size:9px;
                                                          letter-spacing:1.8px;">
                                                    YOUR STYLE. YOUR STORY.
                                                </p>

                                                <p style="margin:17px 0 0;
                                                          color:#B8AEA2;
                                                          font-size:10px;
                                                          line-height:1.7;">
                                                    Made with care. Worn with confidence.
                                                </p>

                                            </td>
                                        </tr>

                                    </table>

                                </td>
                            </tr>
                        </table>

                    </body>
                    </html>
                    """.formatted(
                    safeName,
                    safeOrderNumber,
                    orderDate,
                    safeStatus,
                    safePaymentMethod,
                    safePaymentStatus,
                    itemRows,
                    order.getTotalAmount().toPlainString(),
                    safeAddress,
                    safePhone
            );

            // Plain-text alternative for email clients that do not display HTML.
            String plainText = """
                    Hello %s,

                    Your THREADS order has been received.

                    Order Number: %s
                    Order Date: %s
                    Order Status: %s
                    Payment Method: %s
                    Payment Status: %s

                    ORDER SUMMARY:
                    %s

                    Total: ₹%s

                    DELIVERY ADDRESS:
                    %s

                    Contact: %s

                    Thank you for being part of THREADS.
                    YOUR STYLE. YOUR STORY.
                    """.formatted(
                    customerName,
                    order.getOrderNumber(),
                    orderDate,
                    order.getStatus(),
                    order.getPaymentMethod(),
                    order.getPaymentStatus(),
                    plainItems,
                    order.getTotalAmount().toPlainString(),
                    order.getShippingAddress(),
                    order.getContactPhone()
            );

            helper.setFrom(senderEmail, "THREADS");
            helper.setTo(to);
            helper.setSubject(
                    "Your THREADS Order Confirmation | "
                    + order.getOrderNumber());

            helper.setText(plainText, html);

            mailSender.send(message);

        } catch (MessagingException | MailException
                | UnsupportedEncodingException exception) {

            throw new IllegalStateException(
                    "Unable to send THREADS order confirmation email",
                    exception);
        }
    }
    

    // Sends a premium delivery confirmation email after the order is delivered.
    public void sendOrderDeliveredEmail(
            String to,
            String customerName,
            OrderResponseDTO order,
            LocalDateTime deliveredAt) {

        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    message, true, "UTF-8");

            String safeName = HtmlUtils.htmlEscape(customerName);
            String safeOrderNumber = HtmlUtils.htmlEscape(order.getOrderNumber());
            String safeStatus = HtmlUtils.htmlEscape(order.getStatus());
            String safePaymentMethod = HtmlUtils.htmlEscape(order.getPaymentMethod());
            String safePaymentStatus = HtmlUtils.htmlEscape(order.getPaymentStatus());

            String deliveryDate = deliveredAt.format(
                    DateTimeFormatter.ofPattern(
                            "dd MMMM yyyy, hh:mm a", Locale.ENGLISH));

            StringBuilder itemRows = new StringBuilder();
            StringBuilder plainItems = new StringBuilder();

            // Builds the delivered order item rows.
            for (OrderResponseDTO.OrderItemResponse item : order.getItems()) {

                String safeProductName =
                        HtmlUtils.htmlEscape(item.getProductName());

                String safeSize =
                        HtmlUtils.htmlEscape(item.getSize());

                itemRows.append("""
                        <tr>
                            <td style="padding:14px 8px;
                                       border-bottom:1px solid #EAE4DB;
                                       font-size:13px;
                                       line-height:1.7;">
                                <strong>%s</strong><br>
                                <span style="color:#888078;font-size:11px;">
                                    SIZE: %s &nbsp; | &nbsp; QTY: %d
                                </span>
                            </td>

                            <td align="right"
                                style="padding:14px 8px;
                                       border-bottom:1px solid #EAE4DB;
                                       font-size:12px;
                                       white-space:nowrap;">
                                ₹%s
                            </td>

                            <td align="right"
                                style="padding:14px 8px;
                                       border-bottom:1px solid #EAE4DB;
                                       font-size:12px;
                                       font-weight:bold;
                                       white-space:nowrap;">
                                ₹%s
                            </td>
                        </tr>
                        """.formatted(
                        safeProductName,
                        safeSize,
                        item.getQuantity(),
                        item.getUnitPrice().toPlainString(),
                        item.getSubtotal().toPlainString()
                ));

                plainItems.append(
                        item.getProductName()
                        + " | Size: " + item.getSize()
                        + " | Quantity: " + item.getQuantity()
                        + " | Subtotal: ₹" + item.getSubtotal()
                        + "\n"
                );
            }

            // Premium delivery confirmation email design.
            String html = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <meta charset="UTF-8">
                        <meta name="viewport"
                              content="width=device-width, initial-scale=1.0">
                        <meta name="color-scheme" content="light">
                    </head>

                    <body style="margin:0;padding:0;
                                 background-color:#F5F0E8;
                                 font-family:'DM Sans',Arial,sans-serif;
                                 color:#29251F;">

                        <table width="100%%" cellpadding="0" cellspacing="0"
                               border="0"
                               style="background-color:#F5F0E8;
                                      padding:35px 12px;">

                            <tr>
                                <td align="center">

                                    <table width="600" cellpadding="0"
                                           cellspacing="0" border="0"
                                           style="width:100%%;
                                                  max-width:600px;
                                                  background-color:#FFFFFF;">

                                        <!-- BRAND HEADER -->
                                        <tr>
                                            <td align="center"
                                                style="background-color:#29251F;
                                                       padding:36px 24px 32px;">

                                                <h1 style="margin:0;
                                                           color:#F5F0E8;
                                                           font-family:'Cormorant Garamond',
                                                           Georgia,serif;
                                                           font-size:40px;
                                                           font-weight:500;
                                                           letter-spacing:7px;">
                                                    THREADS
                                                </h1>

                                                <p style="margin:9px 0 0;
                                                          color:#C5AD91;
                                                          font-size:9px;
                                                          letter-spacing:2.2px;">
                                                    MADE WITH CARE. WORN WITH CONFIDENCE.
                                                </p>

                                            </td>
                                        </tr>

                                        <!-- DELIVERY MESSAGE -->
                                        <tr>
                                            <td style="padding:45px 38px 25px;">

                                                <p style="margin:0 0 15px;
                                                          color:#705B46;
                                                          font-size:10px;
                                                          font-weight:bold;
                                                          letter-spacing:2px;">
                                                    DELIVERY CONFIRMATION
                                                </p>

                                                <h2 style="margin:0 0 16px;
                                                           color:#29251F;
                                                           font-family:'Cormorant Garamond',
                                                           Georgia,serif;
                                                           font-size:38px;
                                                           line-height:1.2;
                                                           font-weight:500;">
                                                    Delivered. Enjoy every detail.
                                                </h2>

                                                <p style="margin:0;
                                                          color:#66605A;
                                                          font-size:13px;
                                                          line-height:1.9;">
                                                    Hello <strong>%s</strong>,
                                                    your THREADS order has been
                                                    successfully delivered.
                                                    We hope you enjoy wearing it
                                                    as much as we enjoyed bringing
                                                    it to you.
                                                </p>

                                            </td>
                                        </tr>

                                        <!-- DELIVERY HIGHLIGHT -->
                                        <tr>
                                            <td style="padding:0 38px 28px;">

                                                <table width="100%%" cellpadding="0"
                                                       cellspacing="0" border="0"
                                                       style="background-color:#F5F0E8;">

                                                    <tr>
                                                        <td align="center"
                                                            style="padding:23px 15px;">

                                                            <p style="margin:0 0 8px;
                                                                      color:#705B46;
                                                                      font-size:9px;
                                                                      letter-spacing:2px;">
                                                                DELIVERED SUCCESSFULLY
                                                            </p>

                                                            <p style="margin:0;
                                                                      color:#29251F;
                                                                      font-family:'Cormorant Garamond',
                                                                      Georgia,serif;
                                                                      font-size:23px;">
                                                                Your order is now with you.
                                                            </p>

                                                            <p style="margin:9px 0 0;
                                                                      color:#777068;
                                                                      font-size:11px;">
                                                                %s
                                                            </p>

                                                        </td>
                                                    </tr>

                                                </table>

                                            </td>
                                        </tr>

                                        <!-- ORDER DETAILS -->
                                        <tr>
                                            <td style="padding:0 38px 28px;">

                                                <table cellpadding="0"
                                                       cellspacing="0" border="0"
                                                       style="font-size:12px;
                                                              line-height:1.9;
                                                              color:#55504A;
                                                              border-collapse:collapse;">

                                                    <tr>
                                                        <td style="padding:4px 18px 4px 0;
                                                                   white-space:nowrap;">
                                                            <strong>Order Number</strong>
                                                        </td>
                                                        <td style="padding:4px 0;
                                                                   color:#705B46;
                                                                   font-weight:bold;">
                                                            %s
                                                        </td>
                                                    </tr>

                                                    <tr>
                                                        <td style="padding:4px 18px 4px 0;
                                                                   white-space:nowrap;">
                                                            <strong>Order Status</strong>
                                                        </td>
                                                        <td style="padding:4px 0;">
                                                            %s
                                                        </td>
                                                    </tr>

                                                    <tr>
                                                        <td style="padding:4px 18px 4px 0;
                                                                   white-space:nowrap;">
                                                            <strong>Payment Method</strong>
                                                        </td>
                                                        <td style="padding:4px 0;">
                                                            %s
                                                        </td>
                                                    </tr>

                                                    <tr>
                                                        <td style="padding:4px 18px 4px 0;
                                                                   white-space:nowrap;">
                                                            <strong>Payment Status</strong>
                                                        </td>
                                                        <td style="padding:4px 0;">
                                                            %s
                                                        </td>
                                                    </tr>

                                                </table>

                                            </td>
                                        </tr>

                                        <!-- ORDER SUMMARY -->
                                        <tr>
                                            <td style="padding:5px 38px 32px;">

                                                <h3 style="margin:0 0 16px;
                                                           color:#29251F;
                                                           font-family:'Cormorant Garamond',
                                                           Georgia,serif;
                                                           font-size:25px;
                                                           font-weight:500;
                                                           letter-spacing:1px;">
                                                    Your Order
                                                </h3>

                                                <table width="100%%" cellpadding="0"
                                                       cellspacing="0" border="0"
                                                       style="font-size:11px;
                                                              color:#29251F;
                                                              border-collapse:collapse;">

                                                    <tr>
                                                        <th align="left"
                                                            style="padding:11px 8px;
                                                                   border-top:1px solid #C9B69C;
                                                                   border-bottom:1px solid #C9B69C;
                                                                   color:#705B46;
                                                                   font-size:9px;
                                                                   letter-spacing:1px;">
                                                            ITEM
                                                        </th>

                                                        <th align="right"
                                                            style="padding:11px 8px;
                                                                   border-top:1px solid #C9B69C;
                                                                   border-bottom:1px solid #C9B69C;
                                                                   color:#705B46;
                                                                   font-size:9px;
                                                                   letter-spacing:1px;">
                                                            UNIT PRICE
                                                        </th>

                                                        <th align="right"
                                                            style="padding:11px 8px;
                                                                   border-top:1px solid #C9B69C;
                                                                   border-bottom:1px solid #C9B69C;
                                                                   color:#705B46;
                                                                   font-size:9px;
                                                                   letter-spacing:1px;">
                                                            SUBTOTAL
                                                        </th>
                                                    </tr>

                                                    %s

                                                    <tr>
                                                        <td colspan="2"
                                                            style="padding:19px 8px;
                                                                   border-top:1px solid #C9B69C;
                                                                   color:#29251F;
                                                                   font-size:12px;
                                                                   font-weight:bold;">
                                                            TOTAL
                                                        </td>

                                                        <td align="right"
                                                            style="padding:19px 8px;
                                                                   border-top:1px solid #C9B69C;
                                                                   color:#705B46;
                                                                   font-size:15px;
                                                                   font-weight:bold;
                                                                   white-space:nowrap;">
                                                            ₹%s
                                                        </td>
                                                    </tr>

                                                </table>

                                            </td>
                                        </tr>

                                        <!-- CLOSING -->
                                        <tr>
                                            <td align="center"
                                                style="padding:0 30px 40px;">

                                                <p style="margin:0;
                                                          color:#705B46;
                                                          font-family:'Cormorant Garamond',
                                                          Georgia,serif;
                                                          font-size:24px;
                                                          font-style:italic;">
                                                    Thank you for choosing THREADS.
                                                </p>

                                                <p style="margin:10px 0 0;
                                                          color:#777068;
                                                          font-size:11px;
                                                          line-height:1.8;">
                                                    We look forward to being part
                                                    of your next story.
                                                </p>

                                            </td>
                                        </tr>

                                        <!-- FOOTER -->
                                        <tr>
                                            <td align="center"
                                                style="background-color:#29251F;
                                                       padding:28px 24px 26px;">

                                                <h2 style="margin:0;
                                                           color:#F5F0E8;
                                                           font-family:'Cormorant Garamond',
                                                           Georgia,serif;
                                                           font-size:27px;
                                                           font-weight:500;
                                                           letter-spacing:5px;">
                                                    THREADS
                                                </h2>

                                                <p style="margin:8px 0 0;
                                                          color:#C5AD91;
                                                          font-size:9px;
                                                          letter-spacing:1.8px;">
                                                    YOUR STYLE. YOUR STORY.
                                                </p>

                                                <p style="margin:17px 0 0;
                                                          color:#B8AEA2;
                                                          font-size:10px;">
                                                    MADE WITH CARE. WORN WITH CONFIDENCE.
                                                </p>

                                            </td>
                                        </tr>

                                    </table>

                                </td>
                            </tr>
                        </table>

                    </body>
                    </html>
                    """.formatted(
                    safeName,
                    deliveryDate,
                    safeOrderNumber,
                    safeStatus,
                    safePaymentMethod,
                    safePaymentStatus,
                    itemRows,
                    order.getTotalAmount().toPlainString()
            );

            String plainText = """
                    Hello %s,

                    Your THREADS order has been successfully delivered.

                    Delivery Date: %s
                    Order Number: %s
                    Order Status: %s
                    Payment Method: %s
                    Payment Status: %s

                    YOUR ORDER:
                    %s

                    Total: ₹%s

                    Thank you for choosing THREADS.
                    YOUR STYLE. YOUR STORY.
                    """.formatted(
                    customerName,
                    deliveryDate,
                    order.getOrderNumber(),
                    order.getStatus(),
                    order.getPaymentMethod(),
                    order.getPaymentStatus(),
                    plainItems,
                    order.getTotalAmount().toPlainString()
            );

            helper.setFrom(senderEmail, "THREADS");
            helper.setTo(to);
            helper.setSubject(
                    "Your THREADS Order Has Been Delivered | "
                            + order.getOrderNumber());

            helper.setText(plainText, html);

            mailSender.send(message);

        } catch (MessagingException | MailException
                | UnsupportedEncodingException exception) {

            throw new IllegalStateException(
                    "Unable to send THREADS delivery confirmation email",
                    exception);
        }
    }

}
