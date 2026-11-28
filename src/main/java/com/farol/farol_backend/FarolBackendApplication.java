package com.farol.farol_backend;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FarolBackendApplication {

	public static void main(String[] args) {
		carregarEnvSeExistir();
		SpringApplication.run(FarolBackendApplication.class, args);
	}

	private static void carregarEnvSeExistir() {
		File envFile = new File(".env");
		if (envFile.exists() && envFile.isFile()) {
			try (BufferedReader reader = new BufferedReader(new FileReader(envFile, StandardCharsets.UTF_8))) {
				String linha;
				while ((linha = reader.readLine()) != null) {
					linha = linha.trim();
					if (linha.isEmpty() || linha.startsWith("#")) {
						continue;
					}
					int idx = linha.indexOf('=');
					if (idx > 0) {
						String chave = linha.substring(0, idx).trim();
						String valor = linha.substring(idx + 1).trim();
						if (System.getProperty(chave) == null && System.getenv(chave) == null) {
							System.setProperty(chave, valor);
						}
					}
				}
			} catch (Exception ignored) {
			}
		}
	}

}
