package com.auth.user.adapters.inbound.rest;

import com.auth.user.infra.config.ResourceServerConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
     controllers = {UserController.class},
     properties = "spring.cache.type=none"
)
@AutoConfigureMockMvc
@EnableMethodSecurity
@Import(ResourceServerConfig.class)
abstract class UserControllerTestBase {

   @Autowired
   protected MockMvc mockMvc;

}
