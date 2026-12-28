package edu.sst.homerepairservicehub;

import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import java.util.Set;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DemoData implements CommandLineRunner {
    private final CustomerProfileRepository profiles;
    private final RepairRequestRepository requests;

    public DemoData(CustomerProfileRepository profiles, RepairRequestRepository requests) {
        this.profiles = profiles;
        this.requests = requests;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (profiles.count() > 0) {
            return;
        }

        CustomerProfile sam = profiles.save(new CustomerProfile(
                "Sam Patel", "sam@example.test", "Customer in North District",
                Set.of("north-district")));
        requests.save(new RepairRequest(sam, "Leaking kitchen tap",
                "Kitchen tap leaks at the base", Set.of("plumbing")));
    }
}
