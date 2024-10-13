package com.jackfelle.jfkit;

import android.content.Context;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

@RunWith(AndroidJUnit4.class)
public class LoggerOLDTest
{
	////////////////////////////////////////////////////////////////////////////////////////////////
	// region Properties
	
	private @Nullable LoggerOLD logger;
	
	// endregion
	////////////////////////////////////////////////////////////////////////////////////////////////
	// region Properties (Accessors)
	
	private @NonNull Context getContext() {
		Context retObj = InstrumentationRegistry.getInstrumentation().getTargetContext();
		Assert.assertEquals("com.jackfelle.jfkit.test", retObj.getPackageName());
		return retObj;
	}
	
	private @NonNull LoggerOLD getLogger() {
		LoggerOLD retObj = this.logger;
		Assert.assertNotNull(retObj);
		return retObj;
	}
	
	// endregion
	////////////////////////////////////////////////////////////////////////////////////////////////
	// region Lifecycle
	
	@Before public void setUp() {
		LoggerOLD logger = new LoggerOLD();
		logger.setContext(this.getContext());
		logger.setFileName("Test.log");
		logger.setRotation(LoggerOLD.Rotation.DAY);
		logger.setSeverityFilter(LoggerOLD.Severity.INFO);
		this.logger = logger;
	}
	
	@After public void tearDown() {
		this.deleteTestLogFile();
		this.logger = null;
	}
	
	// endregion
	////////////////////////////////////////////////////////////////////////////////////////////////
	// region Tests
	
	@Test public void testOldPerformance() {
		LoggerOLD logger = this.getLogger();
		
		EnumSet<LoggerOLD.Output> output = LoggerOLD.Output.ALL;
		if(output.contains(LoggerOLD.Output.FILE)) {
			this.deleteTestLogFile();
		}
		
		EnumSet<LoggerOLD.Output> consoleOutput = EnumSet.of(LoggerOLD.Output.CONSOLE);
		int numberOfCycles = 10;
		int numberOfThreads = 100;
		int linesPerThread = 100;
		String tag = "JFKit";
		List<Long> elapsedTimes = new ArrayList<>();
		List<Thread> threads = new ArrayList<>();
		
		for(int i = 0; i < numberOfCycles; i++) {
			int cycle = i + 1;
			logger.log(tag, String.format(Locale.US, "Started logger performance test. [cycle = '%d']", cycle), consoleOutput, LoggerOLD.Severity.EMERGENCY);
			long startTime = System.currentTimeMillis();
			CountDownLatch latch = new CountDownLatch(numberOfThreads);
			for(int j = 0; j < numberOfThreads; j++) {
				int threadNumber = j + 1;
				threads.add(new Thread(() -> {
					for(int k = 0; k < linesPerThread; k++) {
						logger.log(tag, String.format(Locale.US, "Thread %d wrote %d lines. [cycle = '%d']", threadNumber, k + 1, cycle), output, LoggerOLD.Severity.EMERGENCY);
					}
					latch.countDown();
				}));
			}
			for(Thread thread : threads) {
				thread.start();
			}
			try {
				latch.await();
			} catch(InterruptedException exception) {
				logger.log(tag, String.format(Locale.US, "Failed to wait for threads. [cycle = '%d']", cycle), consoleOutput, LoggerOLD.Severity.EMERGENCY);
			}
			long elapsedTime = System.currentTimeMillis() - startTime;
			logger.log(tag, String.format(Locale.US, "Finished logger performance test. [cycle = '%d'; elapsedTime = '%d']", cycle, elapsedTime), consoleOutput, LoggerOLD.Severity.EMERGENCY);
			threads.clear();
			elapsedTimes.add(elapsedTime);
		}
		
		if(output.contains(LoggerOLD.Output.FILE)) {
			int expectedCount = numberOfThreads * linesPerThread * numberOfCycles;
			List<String> lines = this.readTestLogFileLines();
			int count = lines.size();
			Assert.assertTrue(String.format(Locale.US, "The test log file should have %d lines, not %d!\n", expectedCount, count), (count == expectedCount));
		}
		
		long totalTime = 0;
		for(Long elapsedTime : elapsedTimes) {
			totalTime += elapsedTime;
		}
		long averageTime = totalTime / elapsedTimes.size();
		logger.log(tag, String.format(Locale.US, "Logger performance test results available. [average = '%d'; values = '[%s]']", averageTime, elapsedTimes), consoleOutput, LoggerOLD.Severity.EMERGENCY);
	}
	
	// endregion
	////////////////////////////////////////////////////////////////////////////////////////////////
	// region Utilities
	
	private void deleteTestLogFile() {
		LoggerOLD logger = this.logger;
		if(logger == null) {
			return;
		}
		
		File file = logger.currentFile();
		if(file.exists()) {
			Assert.assertTrue(String.format(Locale.US, "Failed to delete the test file. [file = '%s']", file), file.delete());
		}
	}
	
	private @Nullable FileInputStream newInputStream(@NonNull File file) {
		try {
			return new FileInputStream(file);
		} catch(FileNotFoundException exception) {
			return null;
		}
	}
	
	private @NonNull List<String> readTestLogFileLines() {
		File file = this.getLogger().currentFile();
		Assert.assertTrue(String.format(Locale.US, "Test file not found. [file = '%s']", file), file.exists());
		
		FileInputStream inputStream = this.newInputStream(file);
		Assert.assertNotNull(inputStream);
		
		List<String> retObj = new ArrayList<>();
		try {
			BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
			while(true) {
				String line = reader.readLine();
				if(line == null) {
					break;
				}
				retObj.add(line);
			}
		} catch(IOException exception) {
			// Nothing to do.
		} finally {
			try {
				inputStream.close();
			} catch(IOException exception) {
				// Nothing to do.
			}
		}
		return retObj;
	}
	
	// endregion
	////////////////////////////////////////////////////////////////////////////////////////////////
}