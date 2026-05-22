# Eccommerce App with Spring Boot and React

This is a simple e-commerce application built using Spring Boot for the backend and React for the frontend. The application allows users to view products, add them to a cart, and proceed to checkout.

## Front-end

The frontend is built using React and is located in the `/Users/amitkapila/dev/frontends/react/Telusko` directory. It uses Axios to make HTTP requests to the Spring Boot backend. I cloned
the GitHub repository and then ran `npm install` to install the dependencies. After that, I ran `npm run dev` to start the development server.

Here is a brief documentation guide explaining how the React/Axios frontend and Spring Boot backend fields were matched up to fix the application errors.

---

# Mapping React Axios Fields to Spring Boot Backend

When uploading complex objects alongside images (`multipart/form-data`), your frontend React state fields must align perfectly with your backend Java Entity data types.

## 1. Summary of Field Mappings

To prevent conversion crashes, the frontend payload properties were matched to the backend fields as follows:

| React Form Field / State Property | JavaScript Data Treatment | Backend Java Class Variable | Java Field Annotation |
| :--- | :--- | :--- | :--- |
| *(None—Omitted during creation)* | Managed by Database | `private Integer id;` | `@Id`<br>`@GeneratedValue` |
| `name` | String / Text | `private String name;` | None |
| `brand` | String / Text | `private String brand;` | None |
| `description` | String / Text | `private String description;` | None |
| `category` | String / Text | `private String category;` | None |
| `releaseDate` | Date String (`YYYY-MM-DD`) | `private Date releaseDate;` | None |
| `price` | **`parseFloat(value)`** (Number) | `private BigDecimal price;` | None |
| `quantity` | **`parseInt(value, 10)`** (Number) | `private int quantity;` | None |
| `productAvailable` | Boolean (`true` / `false`) | `private Boolean inStock;` | `@JsonProperty("productAvailable")` |

---

## 2. Key Concepts & Fixes Implemented

### Avoid Primitive `null` Crashes

* **The Problem:** The Java backend used primitive types like `int id`. When the frontend sent an upload request without an ID, Jackson tried to read the missing value as a `null`, crashing the server before the database could generate one.
* **The Fix:** Changed `int id` to the object wrapper **`Integer id`** on the backend so it can safely accept a `null` value while the database assigns the auto-increment value.

### Explicit Number Parsing in React

* **The Problem:** HTML input fields return values as Strings by default (e.g., `"45"` and `"299.99"`). Passing these text items inside a JSON blob directly to primitive Java targets caused parsing mismatches.
* **The Fix:** Used `parseInt()` and `parseFloat()` inside the `submitHandler` right before appending the data to `FormData`.

### Explicit Alias Mapping

* **The Problem:** The frontend tracked the availability checkbox using `productAvailable`, while the backend variable was named `inStock`.
* **The Fix:** Attached the `@JsonProperty("productAvailable")` annotation directly above the backend field to handle the naming bridge automatically.


----------------------


### Critical Spring Boot Config for H2 Script Loading
By default, Spring Boot 3.x and 4.x applications attempt to execute initialization scripts (data.sql) before Hibernate has finished auto-generating your entity tables from your @Entity models. This will cause a "Table not found" crash on startup.

To force Spring Boot to wait for Hibernate to create the tables first, open your src/main/resources/application.properties file and append this line:

```text
spring.jpa.defer-datasource-initialization=true
```

------------------

### ResponseEntity

While returning a plain List<Product> works, it forces Spring Boot to assume the HTTP status code should always be 200 OK. Wrapping your response inside a ResponseEntity gives you full programmatic control over the HTTP status codes, headers, and body sent back to your client or frontend.

| Scenario | Return Structure | HTTP Status Code |
| :--- | :--- | :--- |
| **Data found successfully** | `ResponseEntity.ok(data)` | `200 OK` |
| **Product created via POST** | `ResponseEntity.status(HttpStatus.CREATED).body(newProduct)` | `201 CREATED` |
| **Requested item doesn't exist** | `ResponseEntity.status(HttpStatus.NOT_FOUND).build()` | `404 NOT FOUND` |
| **Server catches an exception** | `ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()` | `500 INTERNAL SERVER ERROR` |

####  ResponseEntity<?>

- Any Type Allowed: Returning ResponseEntity<?> means the response body can be a String, a custom User object, a List, or even null, all without changing the method signature.
- Status-Only Responses: It is highly useful when your endpoint only returns an HTTP status code (like 204 No Content or 404 Not Found) and does not contain a body

----------------------

### React front-end

I have a react frontend to my ecommerce app. When I go to http://localhost:5173/product/3 it says loading. It was not hitting http://localhost:8080/api/product/${id}`.

I changed my code so that HttpStatus.FOUND became HttpStatus.OK

```java
@GetMapping("/product/{id}")
public ResponseEntity<Product> getProductById(@PathVariable int id){
Product product = prodService.getProductById(id);
if (product == null) {
return new ResponseEntity<>(HttpStatus.NOT_FOUND);
}
return new ResponseEntity<>(product, HttpStatus.OK);
}
```

Now it works. My Product.jsx works with the code 200 code.

#### What Happened with HttpStatus.FOUND (302)

When your Spring Boot backend returned HttpStatus.FOUND, it sent a 302 Found HTTP status code back to Axios.

*The Web Standard*: A 302 Found status is a Redirection code. It tells an HTTP client: "The data you want is temporarily somewhere else. Go look at the URL provided in the Location header."

*Axios's Reaction*: When Axios sees a 3xx status code, it automatically tries to follow the redirection under the hood or intercepts it as an out-of-bounds browser event. Because you didn't provide a Location header pointing to a new endpoint, the request either stalled out, failed silently, or threw an error that was caught by your catch (error) block.

*The Result*: Because an error or empty redirect occurred, setProduct(response.data) was never executed. The product state remained null, keeping your React app permanently frozen on the "Loading..." screen.

--------------------
#### What is multipart/form-data?
Standard REST APIs usually deal with pure JSON payloads (application/json). But when you introduce images or binary files, standard JSON can't handle it efficiently on its own.

Here is exactly how multipart/form-data and @RequestPart work together to let you send text data and images in a single request.

When you set the header "Content-Type": "multipart/form-data" in React, you are telling the browser: "I am not sending a single plain text body. I am sending a package containing multiple, separate parts."

This react code:

```react
const formData = new FormData();
formData.append("imageFile", image);
formData.append(
"product",
new Blob([JSON.stringify(parsedProduct)], { type: "application/json" })
);
```

Has a "product" and an "imageFile". That then goes into the separate boundaries.

The browser packages this up by creating a random string delimiter called a Boundary. It uses this boundary to split your request body into distinct sections.

If you look back at the raw request text you inspected earlier, you can actually see these exact boundaries:

```text
------WebKitFormBoundaryox4omiDG2ZVQRsw4
Content-Disposition: form-data; name="imageFile"; filename="golf_laser.jpg"
Content-Type: image/jpeg

[RAW BINARY IMAGE DATA LIVES HERE]

------WebKitFormBoundaryox4omiDG2ZVQRsw4
Content-Disposition: form-data; name="product"; filename="blob"
Content-Type: application/json

{"name":"Bushnell Tour V6","brand":"Bushnell","price":299.99...}
------WebKitFormBoundaryox4omiDG2ZVQRsw4--
```

Each part has its own localized Content-Type header right inside the boundary stream!

-----------------------

#### How Spring Boot Uses @RequestPart
On the backend, Spring Boot receives this large, bundled package. Instead of forcing you to manually parse through the boundaries, Spring provides the @RequestPart annotation to let you slice it up automatically.

```java
public ResponseEntity<?> addProduct(
    @RequestPart("product") Product product, 
    @RequestPart MultipartFile imageFile
)
```

Here is how Spring handles each argument:

##### Part A: @RequestPart MultipartFile imageFile
What it looks for: A part in the multi-form package named exactly "imageFile".

What it does: It captures the raw binary bytes of the uploaded file, along with metadata like the original file name (golf_laser.jpg) and file type (image/jpeg). Spring wraps this all neatly into a Java MultipartFile object.

##### Part B: @RequestPart("product") Product product
What it looks for: A part named exactly "product".

What it does: It sees that this section has a content type of application/json. Spring bypasses regular form parameter parsing, pulls the raw JSON string out of that specific boundary section, and hands it directly to your Jackson ObjectMapper. Jackson deserializes that text chunk cleanly into your Java Product entity object.

##### When you omit the explicit string `"product"` inside the annotation and just write:

```java
@RequestPart Product product
```

Spring Boot defaults to using the name of the Java variable as the required matching boundary key.

##### How Spring Boot Matches Them Up Behind the Scenes
When a multipart/form-data request hits this endpoint, Spring Boot inspects the Java method signature and thinks:

    "The developer didn't provide a custom string alias in the annotation, but the variable is named product. Therefore, I will search the incoming HTTP payload for a form boundary section where name="product"."
--------------

### Why Not Just Use @RequestParam or @RequestBody?
@RequestBody assumes the entire HTTP request body is one giant, single JSON string. It fails immediately if binary image data is included.

@RequestParam is designed for flat string text fields or traditional form submission. It is terrible at handling deeply nested, complex multi-attribute data objects like a full Java Product entity model containing strings, arrays, booleans, and big decimals simultaneously.

@RequestPart gives you the absolute best of both worlds: strong type-mapping for complex JSON structures alongside raw binary data streams in a single network trip!

------------------------

### Trying to understand this code, particularly the streamed ContentType and Body:

```java
@GetMapping("/product/{id}/image")
public ResponseEntity<byte[]> getImageByProductId(@PathVariable int id) {
Product product = prodService.getProductById(id);
byte[] imageData = product.getImageData();

    return ResponseEntity.ok()
            .contentType(MediaType.valueOf(product.getImageType()))
            .body(imageData);
}
```

This method is the mirror image of your upload process. When saving the product earlier, you broke down an incoming file into raw binary bytes and stored its file format metadata (like image/jpeg).

This `@GetMapping` endpoint does the exact opposite: it reads those raw database bytes and streams them back to a web browser or a React frontend so it can render a real image on screen.

Here is a breakdown of exactly how `.contentType(...)` and `.body(...)` work together to achieve this.

1. *.contentType(MediaType.valueOf(...))*

A web browser doesn't automatically know what a random stream of binary bytes is supposed to look like. If you just send raw bytes, the browser might get confused, download it as an unreadable .bin file, or try to display it as raw text gibberish.

The __Content-Type__ HTTP header is your way of telling the browser: "Hey, these bytes I am sending you are a JPEG image" or "This is a PNG image."

`product.getImageType():` This pulls the string you saved during upload (e.g., `"image/jpeg"` or `"image/png"`) out of your H2 database.

`MediaType.valueOf(...)`: This converts that raw configuration string into a formal Spring `MediaType` object.

__The Result__: It sets an HTTP response header: `Content-Type: image/jpeg`. When the browser reads this header, it instantly prepares its internal graphics engine to parse the incoming data stream as an image rather than text or code.

----------------------------

2. _.body(imageData)_

The body of a standard API response is usually a JSON string. But a `ResponseEntity` can carry any payload data shape you want.

By declaring the return signature as `ResponseEntity<byte[]>`, you are changing the pipeline from a text-writer to a raw binary data stream.

- `product.getImageData()`: This fetches the primitive byte array (`byte[]`) from the database's `@Lob` (Large Object) column where the image data lives.

- .body(imageData): This dumps those raw binary bytes directly into the main payload section of the HTTP response.

#### How It Looks to the Browser

When a client makes a request to `http://localhost:8080/api/product/1/image`, Spring Boot sends back an HTTP package that looks like this behind the scenes:

```text
HTTP/1.1 200 OK
Content-Type: image/jpeg
Content-Length: 45230

[...Raw Unreadable Binary Bytes Data Stream...]
```

##### Why this is powerful for your Frontend
Because this endpoint returns a perfectly valid HTTP image stream, you don't even need complex Axios fetching logic to show the photo in React! You can plug this API URL straight into a standard HTML `<img>` tag:

```jsx
<img src={`http://localhost:8080/api/product/${product.id}/image`} alt="Product" />
```

The browser will hit your Spring Boot endpoint, read the `Content-Type: image/jpeg` header, consume the binary `body` stream, and paint the image perfectly inside your UI.

--------------------------------

#### The update product endpoint

The service method is a bit more complex than the create product because you have to handle the possibility of both updating text fields and replacing the image file at the same time.

```java
public Product updateProduct(int id, Product product, MultipartFile imageFile) throws IOException {

    product.setImageData(imageFile.getBytes());
    
    product.setImageName(imageFile.getOriginalFilename());
    product.setImageType(imageFile.getContentType());
    return productRepository.save(product);
}
```
If you look at the source for getBytes:

```java
byte[] getBytes() throws IOException;
```

This means that if the user tries to update a product without selecting a new image file, the `imageFile` parameter will be `null`. When you call `imageFile.getBytes()`, it will throw a `NullPointerException` because you are trying to call a method on a `null` object.

This also means you need to change the controller method to allow for the possibility of a `null` image file:

```java
try {
    existingProduct = prodService.updateProduct(id, product, imageFile);
} catch (IOException e) {
            throw new RuntimeException(e);
}
```

The getOriginalFilename() method does not come from your Product model at all.

Instead, it comes directly from Spring Framework's MultipartFile interface, which is the object passing into your controller and service layers alongside your product.