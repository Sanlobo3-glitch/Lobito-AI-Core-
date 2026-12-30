import os

PATH = "app/src/main/res/layout/activity_main.xml"

if os.path.exists(PATH):
    with open(PATH, "r") as f:
        content = f.read()

    # Botón estilo Isla (65dp para coincidir con el ancho de tu CardView)
    clima_button = """<androidx.cardview.widget.CardView
            android:id="@+id/btn_clima_island"
            android:layout_width="65dp"
            android:layout_height="65dp"
            android:layout_marginBottom="12dp"
            app:cardBackgroundColor="#99000000"
            app:cardCornerRadius="32dp"
            app:cardElevation="8dp"
            app:layout_constraintBottom_toTopOf="@id/isla_navegacion_container"
            app:layout_constraintEnd_toEndOf="@id/isla_navegacion_container">
            <ImageView
                android:layout_width="30dp"
                android:layout_height="30dp"
                android:layout_gravity="center"
                android:src="@android:drawable/ic_menu_day"
                app:tint="#FFF" />
        </androidx.cardview.widget.CardView>

        """
    
    if "btn_clima_island" not in content:
        # Insertamos justo antes de la CardView de la isla
        anchor = '<androidx.cardview.widget.CardView'
        new_content = content.replace(anchor, clima_button + anchor, 1)
        with open(PATH, "w") as f:
            f.write(new_content)
        print("[OK] Botón Clima añadido al layout XML.")
    else:
        print("[SKIP] El botón ya existe en el XML.")
