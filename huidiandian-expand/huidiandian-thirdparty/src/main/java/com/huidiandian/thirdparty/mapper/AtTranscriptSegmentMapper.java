package com.huidiandian.thirdparty.mapper;

import com.huidiandian.thirdparty.domain.AtTranscriptSegment;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface AtTranscriptSegmentMapper {
    int insertAtTranscriptSegment(AtTranscriptSegment segment);
    int updateAtTranscriptSegment(AtTranscriptSegment segment);
    int deleteAtTranscriptSegmentById(Long id);
    List<AtTranscriptSegment> selectAtTranscriptSegmentList(AtTranscriptSegment segment);
}
