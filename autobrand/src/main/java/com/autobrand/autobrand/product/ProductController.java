package com.autobrand.autobrand.product;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/products";
    }

    @GetMapping("/products")
    public String listProducts(
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            Model model
    ) {
        model.addAttribute("products", productService.findProducts(name, sortBy, direction));
        model.addAttribute("name", name);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("direction", direction);

        return "products";
    }

    @GetMapping("/products/{id}/edit")
    public String editProduct(@PathVariable Long id, Model model) {
        model.addAttribute("product", productService.getById(id));
        return "product-edit";
    }

    @PostMapping("/products/{id}/edit")
    public String updateProduct(
            @PathVariable Long id,
            @Valid @ModelAttribute Product product,
            BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return "product-edit";
        }

        Product existingProduct = productService.getById(id);

        existingProduct.setImageUrl(product.getImageUrl());
        existingProduct.setName(product.getName());
        existingProduct.setPrice(product.getPrice());
        existingProduct.setCurrency(product.getCurrency());
        existingProduct.setDescription(product.getDescription());
        existingProduct.setExchangeRate(product.getExchangeRate());
        existingProduct.setPriceRon(product.getPriceRon());

        productService.save(existingProduct);

        return "redirect:/products";
    }

    @PostMapping("/products/{id}/delete")
    public String deleteProduct(@PathVariable Long id) {
        productService.deleteById(id);
        return "redirect:/products";
    }

    @PostMapping("/products/scrape")
    public String scrapeNow() {
        productService.scrapeAndSaveProducts();
        return "redirect:/products";
    }
}