package com.pugazhtex.repository;

import com.pugazhtex.model.EnquiryMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface EnquiryMessageRepository extends JpaRepository<EnquiryMessage, Long> {
    List<EnquiryMessage> findByEnquiry_IdOrderByCreatedAtAsc(Long enquiryId);
    List<EnquiryMessage> findByEnquiry_IdInOrderByCreatedAtAsc(Collection<Long> enquiryIds);
}
