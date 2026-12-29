package com.edgareldy.springsecuritytutorial;

import org.springframework.boot.SpringApplication;

/**
 * Runs the application locally against a Testcontainers database.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public class TestSpringSecurityTutorialApplication {

	public static void main(String[] args) {
		SpringApplication.from(SpringSecurityTutorialApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
