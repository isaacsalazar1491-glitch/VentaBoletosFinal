/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.estadio.service;

/**
 *
 * @author isaacgalvez
 */
import com.estadio.model.Boleto;
import com.estadio.model.Evento;
import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.util.List;
import java.util.Properties;

public class ServicioEmail 
{

    private static final String REMITENTE  = "tickethamsteroficial@gmail.com";   
    private static final String CONTRASENA = "yaws iehf ysxb yjwb";  // 

    public void enviarTicket(String destinatario, Evento evento,
                             List<Boleto> boletos, double total) 
    {
        Properties props = new Properties();
        props.put("mail.smtp.auth",            "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host",            "smtp.gmail.com");
        props.put("mail.smtp.port",            "587");

        Session session = Session.getInstance(props, new Authenticator() 
        {
            protected PasswordAuthentication getPasswordAuthentication() 
            {
                return new PasswordAuthentication(REMITENTE, CONTRASENA);
            }
        });

        try 
        {
            Message msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(REMITENTE, "Tickethamster"));
            msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinatario));
            msg.setSubject("Tus boletos para " + evento.getNombre());
            msg.setContent(construirHTML(evento, boletos, total), "text/html; charset=utf-8");

            Transport.send(msg);
            System.out.println("Ticket enviado a: " + destinatario);

        } catch (Exception e) 
        {
            System.err.println("Error al enviar correo: " + e.getMessage());
        }
    }

    private String construirHTML(Evento evento, List<Boleto> boletos, double total) 
    {
        StringBuilder filas = new StringBuilder();
        for (Boleto b : boletos) {
            filas.append(String.format("""
                <tr>
                  <td style='padding:8px 12px;border-bottom:1px solid #f0f0f0;font-weight:600'>%s</td>
                  <td style='padding:8px 12px;border-bottom:1px solid #f0f0f0;color:#6b7280'>%s</td>
                  <td style='padding:8px 12px;border-bottom:1px solid #f0f0f0;text-align:right;font-weight:600'>$%.2f</td>
                </tr>
                """, b.getNumAsiento(), b.getCategoria().name(), b.getPrecio()));
        }

        return String.format("""
            <div style='font-family:Inter,sans-serif;max-width:540px;margin:auto;background:#fff;border-radius:16px;overflow:hidden;border:1px solid #e5e7eb'>
              <div style='background:#2563eb;padding:32px 24px;text-align:center'>
                <h1 style='color:#fff;margin:0;font-size:22px'> Tickethamster</h1>
                <p style='color:#bfdbfe;margin:8px 0 0;font-size:13px'>Confirmación de compra</p>
              </div>
              <div style='padding:28px 24px'>
                <h2 style='margin:0 0 4px;font-size:18px;color:#111827'>%s</h2>
                <p style='margin:0 0 20px;color:#6b7280;font-size:13px'>%s &nbsp;•&nbsp; %s</p>
                <table style='width:100%%;border-collapse:collapse;font-size:13px'>
                  <thead>
                    <tr style='background:#f9fafb'>
                      <th style='padding:8px 12px;text-align:left;color:#374151'>Asiento</th>
                      <th style='padding:8px 12px;text-align:left;color:#374151'>Categoría</th>
                      <th style='padding:8px 12px;text-align:right;color:#374151'>Precio</th>
                    </tr>
                  </thead>
                  <tbody>%s</tbody>
                </table>
                <div style='margin-top:20px;padding:16px;background:#f0f9ff;border-radius:10px;text-align:right'>
                  <span style='font-size:13px;color:#6b7280'>Total pagado</span><br>
                  <span style='font-size:24px;font-weight:900;color:#2563eb'>$%.2f</span>
                </div>
              </div>
              <div style='padding:16px 24px;background:#f9fafb;text-align:center;font-size:11px;color:#9ca3af'>
                Tickethamster &nbsp;•&nbsp; Atmospheric Arena
              </div>
            </div>
            """, evento.getNombre(), evento.getFecha(), evento.getLugar(),
                filas.toString(), total);
    }
}