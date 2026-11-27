package com.ha.writerfilm.member;

import org.apache.ibatis.session.SqlSession;
import org.springframework.stereotype.Repository;

import com.ha.writerfilm.member.dto.MemberDto;

@Repository
public class MemberDaoImpl implements MemberDao {
    final SqlSession sqlSession;

    MemberDaoImpl(SqlSession sqlSession) {
        this.sqlSession = sqlSession;
    }

    @Override
    public MemberDto getMemberDtoByEmail(String email) {
        return sqlSession.selectOne("memberMapper.getMemberDtoByEmail", email);
    }

}
