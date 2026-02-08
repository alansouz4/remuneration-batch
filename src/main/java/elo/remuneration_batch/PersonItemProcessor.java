package elo.remuneration_batch;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.infrastructure.item.ItemProcessor;

public class PersonItemProcessor implements ItemProcessor<Person, Person> {

    private static final Logger log = LoggerFactory.getLogger(PersonItemProcessor.class);

    @Override
    public @Nullable Person process(Person person) throws Exception {

        Person transformedPerson = new Person(person.firstName().toUpperCase(), person.lastName().toUpperCase());

        log.info("Converting: ({}) into ({})", person, transformedPerson);

        return transformedPerson;
    }
}
