package work.aloys.store.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import work.aloys.store.entity.Category;
import work.aloys.store.repository.CategoryRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DataSeeder Unit Tests")
class DataSeederTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private DataSeeder dataSeeder;

    @Test
    @DisplayName("Seeds all 15 categories when none exist")
    void run_seedsAllCategories_whenNoneExist() throws Exception {
        when(categoryRepository.existsByName(any())).thenReturn(false);

        dataSeeder.run();

        // Verify save was called 15 times (one per predefined category)
        verify(categoryRepository, times(15)).save(any(Category.class));
    }

    @Test
    @DisplayName("Does not duplicate categories that already exist")
    void run_skipsExisting_categories() throws Exception {
        // All categories already present
        when(categoryRepository.existsByName(any())).thenReturn(true);

        dataSeeder.run();

        verify(categoryRepository, never()).save(any());
    }

    @Test
    @DisplayName("Seeds only missing categories when some already exist")
    void run_seedsOnlyMissing() throws Exception {
        // First category exists, rest do not
        when(categoryRepository.existsByName("Smartphones")).thenReturn(true);
        when(categoryRepository.existsByName(argThat(name -> !name.equals("Smartphones"))))
                .thenReturn(false);

        dataSeeder.run();

        verify(categoryRepository, times(14)).save(any(Category.class));
    }

    @Test
    @DisplayName("Saved categories have non-blank names and descriptions")
    void run_savedCategoriesHaveValidData() throws Exception {
        when(categoryRepository.existsByName(any())).thenReturn(false);

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        dataSeeder.run();

        verify(categoryRepository, atLeastOnce()).save(captor.capture());
        List<Category> saved = captor.getAllValues();

        saved.forEach(cat -> {
            assertThat(cat.getName()).isNotBlank();
            assertThat(cat.getDescription()).isNotBlank();
        });
    }
}
