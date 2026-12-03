
package com.threads.backend.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.dto.FitProfileResponseDTO;
import com.threads.backend.dto.FitRequestDTO;
import com.threads.backend.dto.FitResponseDTO;
import com.threads.backend.entity.CustomerEntity;
import com.threads.backend.entity.CustomerFitProfileEntity;
import com.threads.backend.entity.FitPreference;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.CustomerFitProfileRepository;
import com.threads.backend.repository.CustomerRepository;

@Service
public class FitService {

    private final CustomerFitProfileRepository fitProfileRepository;
    private final CustomerRepository customerRepository;

    public FitService(
            CustomerFitProfileRepository fitProfileRepository,
            CustomerRepository customerRepository) {

        this.fitProfileRepository = fitProfileRepository;
        this.customerRepository = customerRepository;
    }

    // Save or update measurements and calculate estimated clothing sizes.
    @Transactional
    public FitResponseDTO calculateFit(
            Long customerId,
            FitRequestDTO request) {

        CustomerEntity customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with ID: " + customerId));

        CustomerFitProfileEntity profile = fitProfileRepository
                .findByCustomerId(customerId)
                .orElseGet(CustomerFitProfileEntity::new);

        // Associate the fit profile with its customer.
        profile.setCustomer(customer);

        // Store all six body measurements and the selected fit preference.
        profile.setHeight(request.getHeight());
        profile.setWeight(request.getWeight());
        profile.setChest(request.getChest());
        profile.setWaist(request.getWaist());
        profile.setShoulder(request.getShoulder());
        profile.setInseam(request.getInseam());
        profile.setFitPreference(request.getFitPreference());

        fitProfileRepository.save(profile);

        // Estimate shirt size using both chest and shoulder measurements.
        String shirtSize = applyFitPreference(
                calculateShirtSize(
                        request.getChest(),
                        request.getShoulder()
                ),
                request.getFitPreference()
        );

        // Estimate trouser waist size in inches.
        String trouserSize = calculateTrouserSize(request.getWaist());

        // Assess trouser length using inseam and height.
        String trouserLength = assessTrouserLength(
                request.getHeight(),
                request.getInseam()
        );

        String message = buildFitMessage(
                request,
                trouserLength
        );

        return new FitResponseDTO(
                shirtSize,
                trouserSize,
                request.getFitPreference().name(),
                message
        );
    }

    // Estimate shirt size using chest circumference in centimetres.
    private String calculateChestSize(BigDecimal chest) {

        if (chest.compareTo(BigDecimal.valueOf(89)) <= 0) {
            return "S";
        } else if (chest.compareTo(BigDecimal.valueOf(99)) <= 0) {
            return "M";
        } else if (chest.compareTo(BigDecimal.valueOf(109)) <= 0) {
            return "L";
        } else if (chest.compareTo(BigDecimal.valueOf(119)) <= 0) {
            return "XL";
        } else if (chest.compareTo(BigDecimal.valueOf(129)) <= 0) {
            return "XXL";
        }

        return "XXXL";
    }

    // Estimate shirt size using shoulder width as an additional check.
    private String calculateShoulderSize(BigDecimal shoulder) {

        if (shoulder.compareTo(BigDecimal.valueOf(42)) <= 0) {
            return "S";
        } else if (shoulder.compareTo(BigDecimal.valueOf(44)) <= 0) {
            return "M";
        } else if (shoulder.compareTo(BigDecimal.valueOf(46)) <= 0) {
            return "L";
        } else if (shoulder.compareTo(BigDecimal.valueOf(48)) <= 0) {
            return "XL";
        } else if (shoulder.compareTo(BigDecimal.valueOf(50)) <= 0) {
            return "XXL";
        }

        return "XXXL";
    }

    // Choose the larger of the chest-based and shoulder-based estimates.
    private String calculateShirtSize(
            BigDecimal chest,
            BigDecimal shoulder) {

        String chestSize = calculateChestSize(chest);
        String shoulderSize = calculateShoulderSize(shoulder);

        return getLargerSize(chestSize, shoulderSize);
    }

    // Compare two shirt sizes and return the larger size.
    private String getLargerSize(String firstSize, String secondSize) {

        String[] sizes = {"S", "M", "L", "XL", "XXL", "XXXL"};

        int firstIndex = getSizeIndex(firstSize, sizes);
        int secondIndex = getSizeIndex(secondSize, sizes);

        return sizes[Math.max(firstIndex, secondIndex)];
    }

    // Find the position of a size in the supported size sequence.
    private int getSizeIndex(String size, String[] sizes) {

        for (int i = 0; i < sizes.length; i++) {
            if (sizes[i].equals(size)) {
                return i;
            }
        }

        throw new IllegalArgumentException("Unsupported clothing size");
    }

    // Adjust the shirt size to the customer's preferred fit:
    // SLIM goes one size down, RELAXED one size up, REGULAR stays as calculated.
    private String applyFitPreference(String size, FitPreference preference) {

        String[] sizes = {"S", "M", "L", "XL", "XXL", "XXXL"};

        int index = getSizeIndex(size, sizes);

        if (preference == FitPreference.SLIM) {
            index = Math.max(index - 1, 0);
        } else if (preference == FitPreference.RELAXED) {
            index = Math.min(index + 1, sizes.length - 1);
        }

        return sizes[index];
    }

    // Convert waist circumference from centimetres to estimated inches.
    private String calculateTrouserSize(BigDecimal waist) {

        double waistInches = waist.doubleValue() / 2.54;

        return String.valueOf(Math.round(waistInches));
    }

    // Estimate trouser length using inseam and height together.
    private String assessTrouserLength(
            BigDecimal height,
            BigDecimal inseam) {

        double inseamRatio = inseam.doubleValue() / height.doubleValue();

        if (inseamRatio < 0.43) {
            return "Short";
        } else if (inseamRatio <= 0.47) {
            return "Regular";
        }

        return "Long";
    }

    // Build an explanation using the customer's fit preference and measurements.
    private String buildFitMessage(
            FitRequestDTO request,
            String trouserLength) {

        String preference = request.getFitPreference().name();

        return "Your estimated sizes are based on your chest, shoulder "
                + "and waist measurements. Your trouser length assessment "
                + "is " + trouserLength + ". Your selected fit preference "
                + "is " + preference + " (applied to your shirt size). These are general estimates; "
                + "please compare them with the THREADS size chart before ordering.";
    }

@Transactional(readOnly = true)
public FitProfileResponseDTO getMyFitProfile(Long customerId) {
    CustomerFitProfileEntity profile = fitProfileRepository
        .findByCustomerId(customerId)
        .orElseThrow(() -> new ResourceNotFoundException("Fit profile not found"));

    return new FitProfileResponseDTO(
        profile.getHeight(),
        profile.getWeight(),
        profile.getChest(),
        profile.getWaist(),
        profile.getShoulder(),
        profile.getInseam(),
        profile.getFitPreference().name()
    );
}

@Transactional
public void deleteMyFitProfile(Long customerId) {
    CustomerFitProfileEntity profile = fitProfileRepository
        .findByCustomerId(customerId)
        .orElseThrow(() -> new ResourceNotFoundException("Fit profile not found"));

    fitProfileRepository.delete(profile);
}
}
