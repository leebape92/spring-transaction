package com.example.demo.config.transaction;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.springframework.aop.Advisor;
import org.springframework.aop.aspectj.AspectJExpressionPointcut;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.interceptor.NameMatchTransactionAttributeSource;
import org.springframework.transaction.interceptor.RollbackRuleAttribute;
import org.springframework.transaction.interceptor.RuleBasedTransactionAttribute;
import org.springframework.transaction.interceptor.TransactionAttribute;
import org.springframework.transaction.interceptor.TransactionInterceptor;

// AOP (Aspect-Oriented Programming, 관점 지향 프로그래밍)
// 핵심 비지니스 로직과 공통 부가기능(트랜잭션, 로깅, 보안 등)을 분리해서 한 곳에서 관리하는 기법
// 효과 : 코드 중복 감소, 유지보수 향상
//
// Aspect     : 부가기능 묶음 (예: 트랜잭션)
// Advice     : 실제로 실행될 부가기능 코드 (트랜잭션 시작/커밋/롤백) → TransactionInterceptor
// Join Point : 부가기능이 끼어들 수 있는 실행 시점 (메서드 호출 등)
// Pointcut   : 부가기능을 적용할 "대상 메서드"를 지정하는 표현식
// Advisor    : Pointcut + Advice 조합 (어디에 어떤 기능을 적용할지)
@Configuration
public class TransactionConfig {

    // 적용 범위 : com.example.demo 아래 모든 service 패키지
    private static final String SERVICE_POINTCUT = "execution(* com.example.demo..service..*(..))";

    /**
     * 커스텀 트랜잭션 인터셉터 (Advice)
     * 메서드 이름 패턴으로 트랜잭션 속성을 결정
     */
    @Bean
    public TransactionInterceptor customTransactionInterceptor(TransactionManager txManager) {

        // 읽기 전용 트랜잭션
        RuleBasedTransactionAttribute readOnlyTx = new RuleBasedTransactionAttribute();
        readOnlyTx.setReadOnly(true);
        readOnlyTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);

        // 쓰기 트랜잭션
        // 기본 롤백 규칙은 RuntimeException, Error 만 롤백 → Checked Exception 도 롤백되도록 추가
        RuleBasedTransactionAttribute writeTx = new RuleBasedTransactionAttribute();
        writeTx.setReadOnly(false);
        writeTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        writeTx.setRollbackRules(Collections.singletonList(new RollbackRuleAttribute(Exception.class)));

        // 메서드 이름 패턴 매핑 (더 구체적인 패턴이 우선 적용됨)
        Map<String, TransactionAttribute> txMap = new HashMap<>();
        txMap.put("get*", readOnlyTx);
        txMap.put("find*", readOnlyTx);
        txMap.put("select*", readOnlyTx);

        txMap.put("save*", writeTx);
        txMap.put("update*", writeTx);
        txMap.put("delete*", writeTx);
        txMap.put("*", writeTx);        // 위 패턴에 없는 메서드도 트랜잭션 누락 없이 쓰기로 처리

        NameMatchTransactionAttributeSource source = new NameMatchTransactionAttributeSource();
        source.setNameMap(txMap);

        TransactionInterceptor interceptor = new TransactionInterceptor(txManager, source);
        return interceptor;
    }

    /**
     * 트랜잭션 Advisor = Pointcut(어디에) + Advice(무엇을)
     *
     * @Qualifier 필요 이유 : 스프링 부트가 @Transactional 처리용 TransactionInterceptor 빈을
     *                       따로 하나 등록하기 때문에, 이름으로 우리 인터셉터를 지정해야 함
     */
    @Bean
    public Advisor customTransactionAdvisor(@Qualifier("customTransactionInterceptor") TransactionInterceptor customTxInterceptor) {
        AspectJExpressionPointcut pointcut = new AspectJExpressionPointcut();
        pointcut.setExpression(SERVICE_POINTCUT);
        // pointcut.setExpression("@within(" + Service.class.getName() + ")"); // 비정상 (실습 기록)

        Advisor advisor = new DefaultPointcutAdvisor(pointcut, customTxInterceptor);
        return advisor;
    }
}