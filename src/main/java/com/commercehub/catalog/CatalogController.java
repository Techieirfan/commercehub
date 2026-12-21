package com.commercehub.catalog;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class CatalogController {
    private final CatalogService catalog;
    CatalogController(CatalogService catalog){this.catalog=catalog;}
    @GetMapping("/categories") public List<CatalogService.CategoryView> categories(){return catalog.categories();}
    @PostMapping("/admin/categories") @ResponseStatus(HttpStatus.CREATED)
    public CatalogService.CategoryView createCategory(@Valid @RequestBody CatalogService.CategoryInput body){return catalog.createCategory(body);}
    @PostMapping("/admin/products") @ResponseStatus(HttpStatus.CREATED)
    public CatalogService.ProductView create(@Valid @RequestBody CatalogService.ProductInput body){return catalog.create(body);}
    @GetMapping("/products/{id}") public CatalogService.ProductView get(@PathVariable Long id){return catalog.get(id);}
    @GetMapping("/products") public CatalogService.ProductPage search(@RequestParam(defaultValue="")String q,
        @RequestParam(required=false)String category,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size,
        @RequestParam(defaultValue="name")String sort,@RequestParam(defaultValue="asc")String direction){
        return catalog.search(q,category,page,size,sort,direction);
    }
    @DeleteMapping("/admin/products/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@PathVariable Long id){catalog.archive(id);}
    @PostMapping("/admin/products/{id}/restock")
    public int restock(@PathVariable Long id,@RequestParam int quantity){return catalog.restock(id,quantity);}
}
