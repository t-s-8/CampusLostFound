package com.campuslostfound.api;

import com.campuslostfound.model.Categories;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The categories a report may use.
 *
 * <p>The browser form fills its dropdown from this list instead of hard-coding one, so
 * there is a single place to add a category, and the API can reject anything that is not
 * on it.
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    @GetMapping
    public List<String> list() {
        return Categories.ALL;
    }
}
