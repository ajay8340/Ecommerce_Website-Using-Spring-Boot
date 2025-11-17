package com.ecom.controller;

import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.Principal;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.ObjectUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.ecom.model.Category;
import com.ecom.model.Product;
import com.ecom.model.UserDtls;
import com.ecom.service.CartService;
import com.ecom.service.CategoryService;
import com.ecom.service.ProductService;
import com.ecom.service.UserService;
import com.ecom.util.CommonUtil;

import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class HomeController {

	@Autowired
	private CategoryService categoryService; 
	
	@Autowired
	private ProductService productService; 
	
	@Autowired
	private UserService userService;
	
	@Autowired
	private CommonUtil commonUtil;
	
	@Autowired
	private CartService cartService;
	
	@ModelAttribute
	public void getUserDetails(Principal p, Model m) {
	    if (p != null) {
	        String email = p.getName();
	        UserDtls userDtls = userService.getUserByEmail(email);
	        m.addAttribute("user", userDtls);
	        Integer countCart = cartService.getCountCart(userDtls.getId());
	        m.addAttribute("countCart", countCart);
	    }
	    
	    List<Category> allActiveCategory = categoryService.getAllActiveCategory();
	    m.addAttribute("categorys", allActiveCategory);
	}

	
	@GetMapping("/")
	public String index() {
		return "index";
	}
	
	@GetMapping("/signin")
	public String login() {
		return "login";
	}
	
	@GetMapping("/register")
	public String register() {
		return "register";
	}
	
	@GetMapping("/products")
	public String products(Model m, @RequestParam(value="category",defaultValue = "") String category) {
	List<Category> categories =	categoryService.getAllActiveCategory();
    List<Product> products = productService.getAllActiveProducts(category);
    m.addAttribute("categories", categories);
    m.addAttribute("products", products);
    m.addAttribute("paramValue",category);
		return "product";
	}
	
	@GetMapping("/product/{id}")
	public String product(@PathVariable int id, Model m) {
		Product productById = productService.getProductById(id);
		m.addAttribute("product",productById);
		return "view_product";
	}
	
	@PostMapping("/saveUser")
	public String saveUser(@ModelAttribute UserDtls user, 
	                       @RequestParam("img") MultipartFile file, 
	                       HttpSession session) throws IOException {

	    String imageName = file.isEmpty() ? "default.jpg" : file.getOriginalFilename();
	    user.setProfileImage(imageName);

	    UserDtls saveUser = userService.saveUser(user);

	    if (!ObjectUtils.isEmpty(saveUser)) {
	        if (!file.isEmpty()) {

	            
	            String uploadDir = System.getProperty("user.dir") + "/uploads/profile_img/";
	            File dir = new File(uploadDir);
	            if (!dir.exists()) dir.mkdirs();

	           
	            Path path = Paths.get(uploadDir + file.getOriginalFilename());
	            Files.copy(file.getInputStream(), path, StandardCopyOption.REPLACE_EXISTING);
	        }
	        session.setAttribute("succMsg", "Register successfully");
	    } else {
	        session.setAttribute("errorMsg", "Something went wrong on server");
	    }

	    return "redirect:/register";
	}

	// Forgot password code
	
	@GetMapping("/forgot-password")
	public String showForgotPassword() {
		return "forgot_password.html";
	}
	
	@PostMapping("/forgot-password")
	public String processForgotPassword(@RequestParam String email, HttpSession session, HttpServletRequest request) throws UnsupportedEncodingException, MessagingException {
		
		UserDtls userByEmail = userService.getUserByEmail(email);
		
		if(ObjectUtils.isEmpty(userByEmail)) {
			session.setAttribute("errorMsg", "Invalid email");
		}else {
			
			String resetToken = UUID.randomUUID().toString();
			userService.updateUserResetToken(email, resetToken);

			
			String url = CommonUtil.generateUrl(request) + "/reset-password?token=" + resetToken;

			Boolean sendMail = commonUtil.sendMail(url, email);

			
			
			if(sendMail) {
				session.setAttribute("succMsg", "Please check your email..Password Reset link sent");
			}else {
				session.setAttribute("errorMsg", "Something wrong on server ! Email not send");
			}
		}
		
		return "redirect:/forgot-password";
	}
	
	@GetMapping("/reset-password")
	public String showResetPassword() {
		return "reset_password.html";
	}

	@GetMapping("/search")
	public String searchProduct(@RequestParam String ch, Model m) {
		List<Product> searchProduct = productService.searchProduct(ch);
		m.addAttribute("products",searchProduct);
		List<Category> categories =	categoryService.getAllActiveCategory();
	    m.addAttribute("categories", categories);
			return "product";
	}
}
