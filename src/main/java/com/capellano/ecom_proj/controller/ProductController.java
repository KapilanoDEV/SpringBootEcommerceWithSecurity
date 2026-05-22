package com.capellano.ecom_proj.controller;

import com.capellano.ecom_proj.model.Product;
import com.capellano.ecom_proj.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@CrossOrigin
@RequestMapping("/api")
public class ProductController {

    @Autowired
    private ProductService prodService;
    @GetMapping("/products")
    public ResponseEntity<List<Product>> getProducts(){
        return new ResponseEntity<>(prodService.getProducts(), HttpStatus.OK);

    }

    @GetMapping("/product/{id}")
    public ResponseEntity<Product> getProductById(@PathVariable int id){
        Product product = prodService.getProductById(id);
        if (product == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(product, HttpStatus.OK);
    }

//    @PostMapping("/product")
//    public ResponseEntity<?> addProduct(@RequestPart("product") String productJson, @RequestPart MultipartFile imageFile) {
//        // This will print the exact JSON string received from React directly to your IntelliJ console
//        System.out.println("--- RAW JSON RECEIVED FROM FRONTEND ---");
//        System.out.println(productJson);
//        System.out.println("----------------------------------------");
//
//        return new ResponseEntity<>("Checking data shape", HttpStatus.OK);
//    }
@PostMapping("/product")
public ResponseEntity<?> addProduct(@RequestPart("productToAdd") Product product, @RequestPart MultipartFile imageFile) {
    System.out.println("--- RAW JSON RECEIVED FROM FRONTEND ---");
        System.out.println(product);
        System.out.println("----------------------------------------");
        try {
        // This is the line that actually saves the data into H2!
        Product createdProduct = prodService.addProduct(product, imageFile);
        return new ResponseEntity<>(createdProduct, HttpStatus.CREATED);
        }
        catch (Exception e) {
        return new ResponseEntity<>(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }
}

    @GetMapping("/product/{id}/image")
    public ResponseEntity<byte[]> getImageByProductId(@PathVariable int id) {
        Product product = prodService.getProductById(id);
        byte[] imageData = product.getImageData();

        return ResponseEntity.ok()
                .contentType(MediaType.valueOf(product.getImageType()))
                .body(imageData);
    }

//    ------WebKitFormBoundaryZ0CIcMi9PjZQxbsJ
//    Content-Disposition: form-data; name="product"; filename="blob"
//    Content-Type: application/json

//    {"id":1,"name":"Bushnell Tour V6","description":"High-precision golf laser rangefinder with pinseeker and jolt technology.","brand":"Bushnell","price":299.99,"category":"Electronics","releaseDate":"2026-03-15T00:00:00.000Z","productAvailable":true,"quantity":45,"imageName":"download.jpeg","imageType":"image/jpeg","imageData":"/9j/4AAQS

    @PutMapping("/product/{id}")
    public ResponseEntity<?> updateProduct(@PathVariable int id, @RequestPart Product product, @RequestPart MultipartFile imageFile){
        Product existingProduct = null;
        try {
            existingProduct = prodService.updateProduct(id, product, imageFile);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        if(existingProduct == null) {
            return new ResponseEntity<>("Product not found", HttpStatus.NOT_FOUND);
        }else {
            return new ResponseEntity<>("Product updated", HttpStatus.OK);
        }
    }

    @DeleteMapping("/product/{id}")
    public ResponseEntity<String> deleteProduct(@PathVariable int id){
        Product existingProduct = prodService.getProductById(id);
        if(existingProduct == null) {
            return new ResponseEntity<>("Product not found", HttpStatus.NOT_FOUND);
        }else {
            prodService.deleteProduct(id);
            return new ResponseEntity<>("Product deleted", HttpStatus.OK);
        }
    }

    @GetMapping("/product/{name}")
    public ResponseEntity<List<Product>> findProductsByName(@PathVariable String name) {
        ResponseEntity<List<Product>> product = prodService.getProductsByName(name);
        if (product == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }else {
            return new ResponseEntity<>(product.getBody(), HttpStatus.OK);
        }
    }
}
