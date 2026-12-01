package gytis.courier.adapter.out.security;

import gytis.courier.application.port.out.DemoModePort;
import gytis.courier.exception.ForbiddenException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DemoModeAdapter implements DemoModePort {
    private final boolean isDemo;

    DemoModeAdapter(@Value("${demo.mode}") boolean isDemo) {
        this.isDemo = isDemo;
    }

    @Override
    public void blockInDemo() {
        if (isDemo) {
            throw new ForbiddenException("This action is restricted in demo mode.");
        }
    }
}
