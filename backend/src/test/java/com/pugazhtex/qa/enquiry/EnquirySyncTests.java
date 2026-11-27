package com.pugazhtex.qa.enquiry;

import com.fasterxml.jackson.databind.JsonNode;
import com.pugazhtex.model.Enquiry;
import com.pugazhtex.model.EnquiryStatus;
import com.pugazhtex.qa.BaseQaTest;
import com.pugazhtex.repository.EnquiryRepository;
import com.pugazhtex.service.EnquiryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class EnquirySyncTests extends BaseQaTest {

    @Autowired
    private EnquiryService enquiryService;

    @Autowired
    private EnquiryRepository enquiryRepository;

    private Long createEnquiryFor(TestMemberSession member, String message) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/enquiries")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "silk-pugazh-royal-blue",
                                "message", message
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void testCustomerEnquiryCreation() throws Exception {
        TestMemberSession member = registerFreshMember("enq001");
        mockMvc.perform(post("/api/enquiries")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "silk-pugazh-royal-blue",
                                "message", "Is bridal blouse stitching available?"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.enquiryReference").isNotEmpty())
                .andExpect(jsonPath("$.lastAdminReplyAt").doesNotExist())
                .andExpect(jsonPath("$.closedAt").doesNotExist())
                .andExpect(jsonPath("$.messages.length()").value(1));
    }

    @Test
    void testEnquiryValidation() throws Exception {
        TestMemberSession member = registerFreshMember("enq002");
        mockMvc.perform(post("/api/enquiries")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("productId", "", "message", ""))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testCustomerMyEnquiriesSync() throws Exception {
        TestMemberSession member = registerFreshMember("enq003");
        Long id = createEnquiryFor(member, "Checking delivery lead time");

        mockMvc.perform(get("/api/enquiries/my")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id))
                .andExpect(jsonPath("$.content[0].status").value("NEW"));
    }

    @Test
    void testAdminAllEnquiriesSync() throws Exception {
        TestMemberSession member = registerFreshMember("enq004");
        createEnquiryFor(member, "Admin visibility test");
        String adminToken = loginAsAdmin();

        mockMvc.perform(get("/api/admin/enquiries")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].customerName").isNotEmpty());
    }

    @Test
    void testAdminEnquiryStatusFilter() throws Exception {
        TestMemberSession member = registerFreshMember("enq005");
        createEnquiryFor(member, "Status filter test");
        String adminToken = loginAsAdmin();

        mockMvc.perform(get("/api/admin/enquiries")
                        .param("status", "NEW")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("NEW"));
    }

    @Test
    void testAdminReply() throws Exception {
        TestMemberSession member = registerFreshMember("enq006");
        Long id = createEnquiryFor(member, "Available in maroon?");
        String adminToken = loginAsAdmin();

        mockMvc.perform(post("/api/admin/enquiries/" + id + "/reply")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Yes, showroom piece ready!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REPLIED"))
                .andExpect(jsonPath("$.lastAdminReplyAt").isNotEmpty())
                .andExpect(jsonPath("$.messages.length()").value(2));

        // Verify both admin and customer see identical REPLIED status
        mockMvc.perform(get("/api/enquiries/my")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("REPLIED"));
    }

    @Test
    void testCustomerFollowUp() throws Exception {
        TestMemberSession member = registerFreshMember("enq007");
        Long id = createEnquiryFor(member, "Initial question");
        String adminToken = loginAsAdmin();

        // Admin replies -> automatically REPLIED
        mockMvc.perform(post("/api/admin/enquiries/" + id + "/reply")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Admin response"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REPLIED"));

        // Customer follow-up before 7 days -> automatically returns to NEW in SAME conversation (no duplicate)
        mockMvc.perform(post("/api/enquiries/" + id + "/messages")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Thank you, can I visit tomorrow?"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.messages.length()").value(3));

        // Confirm customer still has only 1 enquiry (no duplicate created)
        mockMvc.perform(get("/api/enquiries/my")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].status").value("NEW"));

        // Stale scheduler run 10 days later must NOT close a NEW enquiry awaiting admin!
        Enquiry afterFollowUp = enquiryRepository.findById(id).orElseThrow();
        enquiryService.closeExpiredRepliedEnquiriesAt(LocalDateTime.now().plusDays(10));
        Enquiry afterStaleScheduler = enquiryRepository.findById(id).orElseThrow();
        assertThat(afterStaleScheduler.getStatus()).isEqualTo(EnquiryStatus.NEW);

        // Admin replies again -> REPLIED again with fresh lastAdminReplyAt
        MvcResult reReplyRes = mockMvc.perform(post("/api/admin/enquiries/" + id + "/reply")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Yes, showroom open 10 AM - 8 PM!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REPLIED"))
                .andExpect(jsonPath("$.messages.length()").value(4))
                .andReturn();

        assertThat(objectMapper.readTree(reReplyRes.getResponse().getContentAsString()).get("lastAdminReplyAt").asText())
                .isNotBlank();
    }

    @Test
    void testAdminUpdateEnquiryStatus() throws Exception {
        TestMemberSession member = registerFreshMember("enq008");
        Long id = createEnquiryFor(member, "Testing 7-day auto-close & manual status lock");
        String adminToken = loginAsAdmin();

        // 1. Direct manual status mutation on NEW enquiry must fail
        mockMvc.perform(put("/api/admin/enquiries/" + id + "/status")
                        .param("status", "CLOSED")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // 2. Admin replies -> REPLIED
        mockMvc.perform(post("/api/admin/enquiries/" + id + "/reply")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Price is Rs. 13,500 with blouse."))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REPLIED"));

        Enquiry replied = enquiryRepository.findById(id).orElseThrow();
        LocalDateTime replyTs = replied.getLastAdminReplyAt();
        assertThat(replyTs).isNotNull();

        // 3. Before 7 full days (e.g., 6 days 23 hours) -> MUST stay REPLIED
        enquiryService.closeExpiredRepliedEnquiriesAt(replyTs.plusDays(6).plusHours(23));
        assertThat(enquiryRepository.findById(id).orElseThrow().getStatus()).isEqualTo(EnquiryStatus.REPLIED);

        // 4. After 7 full days of inactivity -> scheduler automatically transitions to CLOSED
        int closedCount = enquiryService.closeExpiredRepliedEnquiriesAt(replyTs.plusDays(7).plusMinutes(1));
        assertThat(closedCount).isGreaterThanOrEqualTo(1);

        Enquiry closed = enquiryRepository.findDetailById(id).orElseThrow();
        assertThat(closed.getStatus()).isEqualTo(EnquiryStatus.CLOSED);
        assertThat(closed.getClosedAt()).isNotNull();
        assertThat(closed.getMessages()).hasSize(2); // Full message history permanently preserved

        // 5. Running scheduler again is idempotent (0 additional updates)
        int secondRunClosed = enquiryService.closeExpiredRepliedEnquiriesAt(replyTs.plusDays(8));
        assertThat(secondRunClosed).isEqualTo(0);

        // 6. Both Admin and Customer endpoints reflect CLOSED identically
        mockMvc.perform(get("/api/admin/enquiries/" + id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.closedAt").isNotEmpty());

        mockMvc.perform(get("/api/enquiries/my")
                        .header("Authorization", "Bearer " + member.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("CLOSED"))
                .andExpect(jsonPath("$.content[0].messages.length()").value(2));

        // 7. Direct API attempts to reopen CLOSED to NEW or REPLIED MUST fail
        mockMvc.perform(put("/api/admin/enquiries/" + id + "/status")
                        .param("status", "NEW")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/admin/enquiries/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "REPLIED")))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // 8. Replying to CLOSED enquiry (admin or customer) MUST fail
        mockMvc.perform(post("/api/admin/enquiries/" + id + "/reply")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Trying to reopen"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/enquiries/" + id + "/messages")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Followup after close"))))
                .andExpect(status().isBadRequest());

        // 9. New enquiry from same customer after closure creates a SEPARATE NEW thread
        MvcResult newEnqRes = mockMvc.perform(post("/api/enquiries")
                        .header("Authorization", "Bearer " + member.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "silk-pugazh-royal-blue",
                                "message", "Fresh enquiry after previous one closed"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andReturn();

        JsonNode newEnqJson = objectMapper.readTree(newEnqRes.getResponse().getContentAsString());
        assertThat(newEnqJson.get("id").asLong()).isNotEqualTo(id);
        assertThat(newEnqJson.get("enquiryReference").asText()).isNotEqualTo(closed.getEnquiryReference());

        // Original closed conversation remains untouched & preserved in MySQL
        Enquiry preservedClosed = enquiryRepository.findDetailById(id).orElseThrow();
        assertThat(preservedClosed.getStatus()).isEqualTo(EnquiryStatus.CLOSED);
        assertThat(preservedClosed.getMessages()).hasSize(2);
    }
}
