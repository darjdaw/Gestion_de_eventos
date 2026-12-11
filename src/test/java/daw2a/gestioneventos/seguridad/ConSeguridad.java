package daw2a.gestioneventos.seguridad;

import org.springframework.context.annotation.Import;

import java.lang.annotation.*;

/** Para @WebMvcTest: carga la configuración real de seguridad (filtro JWT, roles y CORS). */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import({SecurityConfig.class, JwtService.class, ListaTokensRevocados.class})
public @interface ConSeguridad {
}
