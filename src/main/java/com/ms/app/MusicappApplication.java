package com.ms.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MusicappApplication {
	static {
		// Netty 4.1.128 uses the deprecated sun.misc.Unsafe.allocateMemory path by default.
		// Disable its Unsafe optimizations so it uses the supported Java fallback instead.
		System.setProperty("io.netty.noUnsafe", "true");
	}

	public static void main(String[] args) {
		SpringApplication.run(MusicappApplication.class, args);
	}

}
