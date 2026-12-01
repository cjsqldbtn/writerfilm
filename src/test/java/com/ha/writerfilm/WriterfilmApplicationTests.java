package com.ha.writerfilm;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.ha.writerfilm.member.MemberMapper;

@SpringBootTest
class WriterfilmApplicationTests {
	@Autowired
	MemberMapper mDao;

	@Test
	void getMemberDtoByEmailTest() {
		String email = "a";

		// System.out.println(mDao.getMemberDtoByEmail(email).getMemberId());
	}

}
