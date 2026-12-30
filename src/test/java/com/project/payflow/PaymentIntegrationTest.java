package com.project.payflow;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.project.payflow.dto.LoginRequest;
import com.project.payflow.dto.LoginResponse;
import com.project.payflow.dto.OrderRequest;
import com.project.payflow.dto.OrderResponse;
import com.project.payflow.dto.UserRequest;
import com.project.payflow.events.PaymentApprovedEvent;

import io.awspring.cloud.sns.core.SnsTemplate;
import tools.jackson.databind.ObjectMapper;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class PaymentIntegrationTest {
    @Autowired
    private MockMvc mockMvc; 
    @Autowired
    private ObjectMapper objectMapper; 
    @MockitoBean
    private SnsTemplate snsTemplate; 

    private String registerAndLogin (String name, String email, String password) throws Exception {
        //criacao do usuario
        var userReq = new UserRequest(name, email, password); 
        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(userReq))).andExpect(status().isCreated()); 
        //login do usuario
        var loginReq = new LoginRequest(email, password); 
        String loginJson = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(loginReq))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(); 
        String token = objectMapper.readValue(loginJson, LoginResponse.class).token(); 
        return token; 
    }

    private OrderResponse createOrder(String token, String productName, String amount) throws Exception{
        var orderReq = new OrderRequest(productName, new BigDecimal(amount));
        var orderJson = mockMvc.perform(post("/api/orders").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(orderReq))).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(); 
        OrderResponse orderResp = objectMapper.readValue(orderJson, OrderResponse.class); 
        return orderResp;
    }

    @Test
    void shouldExecuteEntireFluxOfIdempotentPayment() throws Exception{
        //criacao do user
        var userReq = new UserRequest("Emanu", "emanu.integ@email.com", "senha123");
        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(userReq))).andExpect(status().isCreated()); 

        //login e token do user
        var loginReq = new LoginRequest("emanu.integ@email.com", "senha123"); 
        String loginJson = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(loginReq))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(); 
        String token = objectMapper.readValue(loginJson, LoginResponse.class).token(); 

        // 3. Criar Pedido A e Pedido B (POST /api/orders → 201)
        String orderAJson = mockMvc.perform(post("/api/orders")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new OrderRequest("Pedido A", new BigDecimal("150.00")))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        var orderA = objectMapper.readValue(orderAJson, OrderResponse.class);

        String orderBJson = mockMvc.perform(post("/api/orders")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new OrderRequest("Pedido B", new BigDecimal("200.00")))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        var orderB = objectMapper.readValue(orderBJson, OrderResponse.class);

        // 4. Pagar Pedido A SEM Idempotency-Key → 400 Bad Request
        mockMvc.perform(post("/api/orders/" + orderA.id() + "/pay")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isBadRequest());

        // 5. Pagar Pedido A COM Idempotency-Key → 200 OK e status PAID
        mockMvc.perform(post("/api/orders/" + orderA.id() + "/pay")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", "integ-key-1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PAID"));

        // 6. Replay idempotente (MESMA chave no Pedido A) → 200 OK de novo!
        mockMvc.perform(post("/api/orders/" + orderA.id() + "/pay")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", "integ-key-1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PAID"));

        // 7. Testa se o sns so foi chamado uma vez
        verify(snsTemplate, times(1)).convertAndSend(anyString(), any(PaymentApprovedEvent.class));

        // 8. Reutilizar MESMA chave no Pedido B → 422
        mockMvc.perform(post("/api/orders/" + orderB.id() + "/pay")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", "integ-key-1"))
            .andExpect(status().is(422));

        // 9. Tentar pagar Pedido A (já PAID) com chave NOVA → 422 (máquina de estados!)
        mockMvc.perform(post("/api/orders/" + orderA.id() + "/pay")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", "integ-key-2"))
            .andExpect(status().is(422));
    }

    @Test
    void shouldBlockAccessWithoutTokenAndProtectAgainstIdor() throws Exception {
        //acessar pedido sem token -> resposta unauthorized (401)
        mockMvc.perform(get("/api/orders/" + UUID.randomUUID()))
            .andExpect(status().isUnauthorized());

        String aliceToken = registerAndLogin("Alice", "alice@email.com", "senha123");
        OrderResponse aliceOrder = createOrder(aliceToken, "Mouse", "120.00");

        String bobToken = registerAndLogin("Bob", "bob@email.com", "senha123");

        //protecao contra IDOR: so donos dos seus pedidos conseguem ver seus pedidos
        mockMvc.perform(get("/api/orders/" + aliceOrder.id())
                .header("Authorization", "Bearer " + bobToken))
            .andExpect(status().isNotFound());

        //tentar pagar pedido de outra pessoa -> ressourceNotFound
        mockMvc.perform(post("/api/orders/" + aliceOrder.id() + "/pay")
                .header("Authorization", "Bearer " + bobToken)
                .header("Idempotency-Key", "bob-idor-key"))
            .andExpect(status().isNotFound());
    }
}
