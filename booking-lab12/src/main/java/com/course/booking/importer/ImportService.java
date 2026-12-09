package com.course.booking.importer;

import com.course.booking.common.ConflictException;
import com.course.booking.common.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.repository.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.repository.JobRestartException;
import org.springframework.batch.core.JobParametersInvalidException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class ImportService {

    private final JobLauncher importJobLauncher;
    private final Job importCustomersJob;
    private final JobExplorer jobExplorer;
    private final ImportFileResolver fileResolver;

    public ImportService(@Qualifier("importJobLauncher") JobLauncher importJobLauncher,
                         Job importCustomersJob, JobExplorer jobExplorer, ImportFileResolver fileResolver) {
        this.importJobLauncher = importJobLauncher;
        this.importCustomersJob = importCustomersJob;
        this.jobExplorer = jobExplorer;
        this.fileResolver = fileResolver;
    }

    /**
     * ЛР11 п.11: ідентифікуючі параметри job = ім'я файлу + SHA-256 його вмісту. Той самий файл дає ті самі параметри,
     * і Spring Batch відмовляє у повторному запуску вже завершеного job (-> 409). Параметр force=true додає
     * унікальний runId, тобто створює новий JobInstance: свідомий повторний запуск.
     */
    public ImportStartedDto start(String fileName, boolean force) {
        Path file = fileResolver.resolve(fileName);
        JobParametersBuilder builder = new JobParametersBuilder()
                .addString("fileName", fileName)
                .addString("fileHash", sha256(file))
                .addString("filePath", file.toString(), false);
        if (force) {
            builder.addString("runId", UUID.randomUUID().toString());
        }
        JobParameters parameters = builder.toJobParameters();
        try {
            JobExecution execution = importJobLauncher.run(importCustomersJob, parameters);
            return new ImportStartedDto(execution.getId(), execution.getStatus().name(),
                    "/api/v1/admin/imports/" + execution.getId());
        } catch (JobInstanceAlreadyCompleteException e) {
            throw new ConflictException("File '" + fileName + "' was already imported; use force=true to run it again");
        } catch (JobExecutionAlreadyRunningException e) {
            throw new ConflictException("Import of '" + fileName + "' is already running");
        } catch (JobRestartException | JobParametersInvalidException e) {
            throw new IllegalStateException("Cannot start import: " + e.getMessage(), e);
        }
    }

    public ImportStatusDto status(Long executionId) {
        JobExecution execution = jobExplorer.getJobExecution(executionId);
        if (execution == null) {
            throw new NotFoundException("Import execution not found with id: " + executionId);
        }
        long read = 0, write = 0, filter = 0, skip = 0;
        for (StepExecution step : execution.getStepExecutions()) {
            read += step.getReadCount();
            write += step.getWriteCount();
            filter += step.getFilterCount();
            skip += step.getSkipCount();
        }
        return new ImportStatusDto(execution.getId(), execution.getStatus().name(),
                execution.getExitStatus().getExitCode(), execution.getStartTime(), execution.getEndTime(),
                read, write, filter, skip);
    }

    private String sha256(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) {
                digest.update(buffer, 0, n);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
