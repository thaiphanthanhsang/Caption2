package eiu.officehours.infrastructure.configuration;

import eiu.officehours.application.port.UnitOfWork;

import org.springframework.aop.Advisor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.interceptor.*;

import java.lang.reflect.Method;
import java.util.Arrays;

/** Metadata của application được adapter chuyển thành transaction Spring tại runtime. */
@Configuration(proxyBeanMethods = false)
public class UseCaseTransactions {
    @Bean
    static Advisor useCaseTransactionAdvisor(
            org.springframework.beans.factory.BeanFactory beanFactory) {
        TransactionAttributeSource source =
                new AbstractFallbackTransactionAttributeSource() {
                    protected TransactionAttribute findTransactionAttribute(Class<?> type) {
                        return attribute(type.getAnnotation(UnitOfWork.class));
                    }

                    protected TransactionAttribute findTransactionAttribute(Method method) {
                        return attribute(method.getAnnotation(UnitOfWork.class));
                    }
                };
        TransactionInterceptor interceptor = new TransactionInterceptor();
        interceptor.setTransactionManagerBeanName("transactionManager");
        interceptor.setBeanFactory(beanFactory);
        interceptor.setTransactionAttributeSource(source);
        BeanFactoryTransactionAttributeSourceAdvisor advisor =
                new BeanFactoryTransactionAttributeSourceAdvisor();
        advisor.setTransactionAttributeSource(source);
        advisor.setAdvice(interceptor);
        return advisor;
    }

    private static TransactionAttribute attribute(UnitOfWork annotation) {
        if (annotation == null) return null;
        RuleBasedTransactionAttribute result = new RuleBasedTransactionAttribute();
        result.setReadOnly(annotation.readOnly());
        result.setPropagationBehaviorName("PROPAGATION_" + annotation.propagation().name());
        result.setIsolationLevelName("ISOLATION_" + annotation.isolation().name());
        result.setRollbackRules(
                Arrays.stream(annotation.noRollbackFor())
                        .map(type -> (RollbackRuleAttribute) new NoRollbackRuleAttribute(type))
                        .toList());
        return result;
    }
}
