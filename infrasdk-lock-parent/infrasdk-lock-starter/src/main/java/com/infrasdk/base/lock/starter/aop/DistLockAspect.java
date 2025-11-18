package com.infrasdk.base.lock.starter.aop;

import com.infrasdk.base.lock.api.annotation.DistLock;
import com.infrasdk.base.lock.api.enums.LockFlag;
import com.infrasdk.base.lock.api.enums.LockScene;
import com.infrasdk.base.lock.api.enums.LockType;
import com.infrasdk.base.lock.api.template.LockTemplate;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.core.StandardReflectionParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.lang.reflect.Method;
import java.time.Duration;

/**
 * DistLock 注解切面
 * <p>
 * 作用：
 * 1. 拦截带有 @DistLock 的方法；
 * 2. 使用 SpEL 解析注解中的 key 表达式；
 * 3. 调用 LockTemplate 执行“加锁 + 业务逻辑 + 解锁”。
 */
@Aspect
public class DistLockAspect {

    /**
     * 锁执行模板，由 LockManager 实现并通过自动配置注入。
     */
    private final LockTemplate lockTemplate;

    /**
     * SpEL 表达式解析器。
     */
    private final ExpressionParser expressionParser = new SpelExpressionParser();

    /**
     * 参数名发现器，用于将方法参数名绑定到 SpEL 上下文。
     */
    private final ParameterNameDiscoverer parameterNameDiscoverer =
            new StandardReflectionParameterNameDiscoverer();

    /**
     * 构造方法。
     *
     * @param lockTemplate 分布式锁执行模板
     */
    public DistLockAspect(LockTemplate lockTemplate) {
        this.lockTemplate = lockTemplate;
    }

    /**
     * 环绕通知，拦截所有带有 @DistLock 注解的方法。
     *
     * @param joinPoint 切点
     * @param distLock  注解实例
     * @return 方法执行结果
     * @throws Throwable 原始方法可能抛出的异常
     */
    @Around("@annotation(distLock)")
    public Object around(ProceedingJoinPoint joinPoint, DistLock distLock) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        String businessKey = parseKey(distLock.key(), method, joinPoint.getArgs());

        LockScene scene = distLock.scene();
        LockType lockType = distLock.lockType();
        LockFlag flag = distLock.flag();
        Duration lease = Duration.ofMillis(distLock.leaseMillis());
        Duration wait = Duration.ofMillis(distLock.waitMillis());

        // 调用 LockTemplate 执行加锁逻辑
        return lockTemplate.execute(scene, businessKey, lockType, flag, lease, wait, () -> {
            try {
                return joinPoint.proceed();
            } catch (RuntimeException e) {
                throw e;
            } catch (Throwable throwable) {
                throw new RuntimeException(throwable);
            }
        });
    }

    /**
     * 使用 SpEL 解析注解中的 key 表达式。
     *
     * @param spel   SpEL 表达式，例如 "#orderId"
     * @param method 当前方法
     * @param args   方法参数值
     * @return 解析后的业务 key 字符串
     */
    private String parseKey(String spel, Method method, Object[] args) {
        EvaluationContext context = new StandardEvaluationContext();
        String[] parameterNames = parameterNameDiscoverer.getParameterNames(method);
        if (parameterNames != null) {
            for (int i = 0; i < parameterNames.length; i++) {
                context.setVariable(parameterNames[i], args[i]);
            }
        }
        Object value = expressionParser.parseExpression(spel).getValue(context);
        return String.valueOf(value);
    }
}
