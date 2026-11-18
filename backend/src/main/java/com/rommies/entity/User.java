
@Bean 
@Data
@Entity
@Lombok
public class User{
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) 
    private Long id;
    private String email;
    private String password;
    private String name;
    private String phone;
    private String role;
    
}