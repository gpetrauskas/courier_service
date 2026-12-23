package gytis.courier.application.service.security;

import gytis.courier.application.port.in.security.ChangePasswordUseCase;
import gytis.courier.application.command.PasswordChangeCommand;
import gytis.courier.application.port.out.DemoModePort;
import gytis.courier.application.port.out.person.PersonCommandPort;
import gytis.courier.domain.person.Person;
import gytis.courier.domain.exception.ResourceNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class PasswordChangeService implements ChangePasswordUseCase {
    private final PasswordEncoder passwordEncoder;
    private final PersonCommandPort managementPort;
    private final DemoModePort demo;

    public PasswordChangeService(PasswordEncoder passwordEncoder, PersonCommandPort managementPort, DemoModePort demo) {
        this.passwordEncoder = passwordEncoder;
        this.managementPort = managementPort;
        this.demo = demo;
    }

    @Override
    public void changePassword(PasswordChangeCommand command) {
        demo.blockInDemo();

        Person person = managementPort.findById(command.personId())
                .orElseThrow(() -> new ResourceNotFoundException("Person not found"));

        if (!passwordEncoder.matches(command.currentPassword(), person.getPassword())) {
            throw new IllegalStateException("Current password is incorrect");
        }

        person.updatePasswordHash(passwordEncoder.encode(command.newPassword()));
        managementPort.save(person);
    }
}
