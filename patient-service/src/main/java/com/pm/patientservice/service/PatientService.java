package com.pm.patientservice.service;

import com.pm.patientservice.dto.PatientRequestDto;
import com.pm.patientservice.dto.PatientResponseDto;
import com.pm.patientservice.exception.EmailAlreadyExistsException;
import com.pm.patientservice.exception.PatientNotfoundException;
import com.pm.patientservice.grpc.BillingServiceGrpcClient;
import com.pm.patientservice.kafka.KafkaPub;
import com.pm.patientservice.mapper.PatientMapper;
import com.pm.patientservice.model.Patient;
import com.pm.patientservice.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class PatientService {
    @Autowired
    private final PatientRepository patientRepository;
    @Autowired
    private final BillingServiceGrpcClient grpcClient;
    @Autowired
    private final KafkaPub kafkaPub;


    public PatientService(PatientRepository patientRepository, BillingServiceGrpcClient grpcClient, KafkaPub kafkaPub) {
        this.patientRepository = patientRepository;
        this.grpcClient = grpcClient;
        this.kafkaPub = kafkaPub;
    }

    public List<PatientResponseDto> getPatients(){
        List<Patient> patients=patientRepository.findAll();
        return patients.stream()
                .map(patient -> PatientMapper.toPatientResponse(patient))
                .toList();
    }

    public PatientResponseDto createPatient(PatientRequestDto patientRequestDto){
        if(patientRepository.existsByEmail(patientRequestDto.getEmail())){
            throw new EmailAlreadyExistsException("A patient with this Email already exists: "+patientRequestDto.getEmail());
        }
        Patient newPatient=patientRepository.save
                (PatientMapper.toPatient(patientRequestDto));
        // Billing Account created using Grpc event
        grpcClient.createBillingAccount(newPatient.getId().toString(), newPatient.getName(), newPatient.getEmail());
        // Kafka Producer used to send event whenever the patient created
        kafkaPub.sendEvent(newPatient);
        return PatientMapper.toPatientResponse(newPatient);
    }

    public PatientResponseDto updatePatient(UUID id, PatientRequestDto patientRequestDto){
        Patient patient=patientRepository.findById(id).
                orElseThrow(()->new PatientNotfoundException("Patient with Given Not found: "+id));
        if (patientRepository.existsByEmailAndIdNot(patient.getEmail(), id)) {
            throw new EmailAlreadyExistsException("Email already in use: " + patientRequestDto.getEmail());
        }
        patient.setName(patientRequestDto.getName());
        patient.setEmail(patientRequestDto.getEmail());
        patient.setAddress(patientRequestDto.getAddress());
        patient.setDateOfBirth(LocalDate.parse(patientRequestDto.getDateOfBirth()));

        Patient updatedPatient=patientRepository.save(patient);

        return PatientMapper.toPatientResponse(updatedPatient);
    }

    public void deletePatient(UUID id){
        patientRepository.deleteById(id);
    }
}
