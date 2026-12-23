package gytis.courier.application.service.person;

import gytis.courier.application.command.UpdatePersonCommand;
import gytis.courier.application.port.in.person.PersonCommandUseCase;
import gytis.courier.application.port.out.DemoModePort;
import gytis.courier.application.port.out.person.PersonCommandPort;
import gytis.courier.domain.person.DeletionPolicy;
import gytis.courier.domain.person.Person;
import gytis.courier.domain.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class PersonCommandCommandService implements PersonCommandUseCase {
    private final PersonCommandPort managementPort;
    private final DeletionPolicy deletionPolicy;
    private final DemoModePort demo;

    public PersonCommandCommandService(PersonCommandPort managementPort, DeletionPolicy deletionPolicy, DemoModePort demo) {
        this.managementPort = managementPort;
        this.deletionPolicy = deletionPolicy;
        this.demo = demo;
    }

    @Override
    public void updatePersonDetails(UpdatePersonCommand command, Long id) {
        Objects.requireNonNull(command);

        demo.blockInDemo();

        Person person = managementPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No person found"));

        person.update(command.name(), command.email(), command.phoneNumber());

        managementPort.save(person);
    }

    @Override
    public void deletePerson(Long id) {
        demo.blockInDemo();

        Person person = managementPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Person not found"));
        person.delete(deletionPolicy);

        managementPort.save(person);
    }
}
