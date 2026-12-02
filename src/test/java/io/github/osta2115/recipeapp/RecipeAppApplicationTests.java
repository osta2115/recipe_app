package io.github.osta2115.recipeapp;

import io.github.osta2115.recipeapp.base.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class RecipeAppApplicationTests {

    @Test
    void contextLoads() {
    }

}
